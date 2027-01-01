/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.provider.Endpoint;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.WireFormat;
import dev.jstech.agents.server.QuestionLimit;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Which real provider stands behind each in-game model, in a file of the machine it is on: the player's own, or the
 * server's. The server's file holds its keys; a player's are kept apart, in their own folder ({@link KeyRing}), since
 * the game's is what modpacks are made of. Nothing of either is ever sent to anybody: not the player's to the server,
 * nor the server's to a player. That is why it is a file of its own, and not one of the settings a server hands to who
 * joins.
 */
public final class ProviderBook {

    private final PrivateFile file;
    private final Side side;
    /* A player's keys; null for a server, whose file is its owner's alone. */
    @Nullable
    private final KeyRing ring;
    private final Map<String, Provider> models = new LinkedHashMap<>();
    private final Map<Brand, Provider> shared = new EnumMap<>(Brand.class);
    private final Set<Brand> sharing = EnumSet.noneOf(Brand.class);
    private final List<String> wrong = new ArrayList<>();
    /* The settings as they were read, so that what another version of the mod put there stays. */
    @Nullable
    private Config kept;
    private String autopilot = "";
    private int questionsAnHour = QUESTIONS_AN_HOUR;
    private int wakesAnHour = WAKES_AN_HOUR;
    private Effort mostEffort = MOST_EFFORT;
    /* Whether a player may let an agent go on by itself here, and how often one question may ask these providers. */
    private boolean auto = true;
    private int mostSteps;
    private long tokensAnHour = TOKENS_AN_HOUR;
    private long allTokensAnHour;
    private boolean loaded;

    /** How many questions an hour a player asks with the server's keys, unless the server says otherwise. */
    public static final int QUESTIONS_AN_HOUR = 30;
    /** The most a server may set it to. */
    public static final int MOST_QUESTIONS = 10_000;
    /** How many times an hour one deployed agent wakes at most, unless the server says otherwise. */
    public static final int WAKES_AN_HOUR = 30;
    /** How many tokens an hour one player's questions take of the server's provider, unless the server says otherwise. */
    public static final long TOKENS_AN_HOUR = 3_000_000L;
    private static final Effort MOST_EFFORT = Effort.HIGH;

    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");
    private static final int VERSION = 1;
    private static final String VERSIONED = "settings_version";
    private static final String FORMAT = "format";
    private static final String URL = "url";
    private static final String KEY = "key";
    private static final String MODEL = "model";
    private static final String PICTURES = "picture_model";
    private static final String SAME = "same_for_all";
    private static final String AUTOPILOT = "autopilot";
    private static final String QUESTIONS = "questions_an_hour";
    private static final String WAKES = "wakes_an_hour";
    private static final String EFFORT = "most_effort";
    private static final String AUTO = "auto_mode";
    private static final String STEPS = "most_steps";
    private static final String TOKENS = "tokens_an_hour";
    private static final String ALL_TOKENS = "all_tokens_an_hour";
    /* What a server's owner writes in place of a key that is in the machine's environment, and nowhere in a file. */
    private static final String ENVIRONMENT = "env:JSAGENTS_";
    private static final int ENV = "env:".length();

    /** Whose providers they are. */
    public enum Side {

        /** One player's, on their own machine. */
        PLAYER("jsagents-client.toml", List.of(
                " The providers behind the agents' models, for the player of this machine. Your keys are not here: they"
                        + " are in the folder .jsagents of your own, since this one goes into modpacks.",
                " The game's own screen for this is easier: open an agent's program and choose Providers.")),
        /** A server's, which serve every player with none of their own. */
        SERVER("jsagents-server.toml", List.of(
                " The providers that answer the players who set none of their own. It holds your keys: give this file"
                        + " to nobody.",
                " No player is ever sent a key. What they ask with yours goes through this server.",
                " Changes are read when the server starts, or on /jsagents reload."));

        private final String file;
        private final List<String> head;

        Side(final String file, final List<String> head) {
            this.file = file;
            this.head = head;
        }

        /** Its file's name, in the folder of settings. */
        public String file() {
            return file;
        }
    }

    /** A server's, in {@code folder}. */
    public static ProviderBook ofServer(final Path folder) {
        return new ProviderBook(folder, Side.SERVER, null);
    }

    /** A player's, its settings in {@code folder} and its keys in {@code ring}. */
    public static ProviderBook ofPlayer(final Path folder, final KeyRing ring) {
        return new ProviderBook(folder, Side.PLAYER, ring);
    }

    private ProviderBook(final Path folder, final Side side, @Nullable final KeyRing ring) {
        this.file = new PrivateFile(folder.resolve(side.file()));
        this.side = side;
        this.ring = ring;
    }

    /**
     * Reads the file, or writes an empty one where there is none. One that does not read is left as it is, and what
     * was read before goes on.
     *
     * @return whether it read
     */
    public synchronized boolean load() {
        if (ring != null) {
            ring.load();
        }
        if (!file.exists()) {
            clear();
            loaded = true;
            save();
            return true;
        }
        final Optional<Config> read = file.read();
        if (read.isEmpty()) {
            if (!loaded) {
                // Whoever wrote it may have forbidden agents at work: until it reads, none works.
                clear();
                wakesAnHour = 0;
            }
            wrong.clear();
            wrong(file.name() + " does not read");
            return false;
        }
        clear();
        loaded = true;
        kept = read.get();
        if (take(read.get())) {
            // A key found in the game's folder was moved out of it, so it goes from there.
            save();
        }
        check();
        return true;
    }

    /** Reads it again when somebody wrote it since: a player by hand, or another game of theirs. */
    public synchronized void refresh() {
        if (file.changed()) {
            load();
        }
    }

    /** Writes the file whole, or leaves the old one. Whether it was written. */
    public synchronized boolean save() {
        return file.write(written());
    }

    /** The provider that answers for {@code model}: its agent's, when all of its models share one, or its own. */
    public synchronized Provider of(final AgentModel model) {
        return sharing.contains(model.brand()) ? shared(model.brand()) : own(model);
    }

    /** The provider set for that model alone. */
    public synchronized Provider own(final AgentModel model) {
        return whole(models.getOrDefault(model.id(), Provider.NONE), model.id());
    }

    public synchronized void own(final AgentModel model, final Provider provider) {
        models.put(model.id(), apart(provider, model.id()));
    }

    /** The provider set for every model of that agent. */
    public synchronized Provider shared(final Brand brand) {
        return whole(shared.getOrDefault(brand, Provider.NONE), brand.id());
    }

    public synchronized void shared(final Brand brand, final Provider provider) {
        shared.put(brand, apart(provider, brand.id()));
    }

    /** Whether one provider answers for all of that agent's models. */
    public synchronized boolean sharing(final Brand brand) {
        return sharing.contains(brand);
    }

    public synchronized void sharing(final Brand brand, final boolean all) {
        if (all) {
            sharing.add(brand);
        } else {
            sharing.remove(brand);
        }
    }

    /** The model that answers what Frames 12's Autopilot cannot, by its id; empty for whichever is within reach. */
    public synchronized String autopilot() {
        return autopilot;
    }

    /** How many questions an hour each player asks with this server's keys. */
    public synchronized int questionsAnHour() {
        return questionsAnHour;
    }

    /** How many times an hour one deployed agent wakes at most; 0 when none may work here. */
    public synchronized int wakesAnHour() {
        return wakesAnHour;
    }

    /** How many tokens an hour the questions of one player take, read and written together; 0 for any. */
    public synchronized long tokensAnHour() {
        return tokensAnHour;
    }

    /** How many tokens an hour the questions of all the players take together; 0 for any. */
    public synchronized long allTokensAnHour() {
        return allTokensAnHour;
    }

    /** The hardest an agent tries with this book's keys. */
    public synchronized Effort mostEffort() {
        return mostEffort;
    }

    /** Whether a player may set an agent to go on by itself on this server, asking about next to nothing. */
    public synchronized boolean auto() {
        return auto;
    }

    /** How often one question may ask this book's providers at most; 0 for as often as it takes. */
    public synchronized int mostSteps() {
        return mostSteps;
    }

    /** The ids of the models this book has a provider ready for. */
    public synchronized List<String> ready() {
        return AgentModels.ALL.stream().filter(model -> of(model).ready()).map(AgentModel::id).toList();
    }

    /** What is wrong in the file, a short line for each thing and never a key nor an address. */
    public synchronized List<String> wrong() {
        return List.copyOf(wrong);
    }

    /* A provider with its key: from the player's own folder, or from where the server's owner said it is. */
    private Provider whole(final Provider of, final String slot) {
        final String key = ring != null ? ring.key(Endpoint.origin(of.url()), slot)
                : of.key().startsWith(ENVIRONMENT) ? Optional.ofNullable(System.getenv(of.key().substring(ENV)))
                .orElse("") : of.key();
        return key.equals(of.key()) ? of : new Provider(of.format(), of.url(), key, of.model(), of.pictureModel());
    }

    /* The same provider as it is kept here, its key put where keys are kept. */
    private Provider apart(final Provider provider, final String slot) {
        if (ring == null) {
            return provider;
        }
        final String origin = Endpoint.origin(provider.url());
        if (!origin.isEmpty()) {
            ring.key(origin, slot, provider.key());
        }
        return new Provider(provider.format(), provider.url(), "", provider.model(), provider.pictureModel());
    }

    private void clear() {
        models.clear();
        shared.clear();
        sharing.clear();
        wrong.clear();
        kept = null;
        autopilot = "";
        questionsAnHour = QUESTIONS_AN_HOUR;
        wakesAnHour = WAKES_AN_HOUR;
        mostEffort = MOST_EFFORT;
        auto = true;
        mostSteps = 0;
        tokensAnHour = TOKENS_AN_HOUR;
        allTokensAnHour = 0L;
    }

    /* Takes what the file says; whether a player's key stood in it, which is no place for one. */
    private boolean take(final Config in) {
        boolean moved = false;
        autopilot = in.get(AUTOPILOT) instanceof String named ? named : "";
        questionsAnHour = number(in, QUESTIONS, QUESTIONS_AN_HOUR);
        wakesAnHour = number(in, WAKES, WAKES_AN_HOUR);
        tokensAnHour = tokens(in, TOKENS, TOKENS_AN_HOUR);
        allTokensAnHour = tokens(in, ALL_TOKENS, 0L);
        auto = !Boolean.FALSE.equals(in.get(AUTO));
        mostSteps = number(in, STEPS, 0);
        if (in.get(EFFORT) instanceof Object said) {
            final Optional<Effort> effort = Effort.of(said.toString());
            effort.ifPresentOrElse(some -> mostEffort = some, () -> wrong(EFFORT + " = " + said
                    + " is none of low, medium, high, extra and max, so it is " + MOST_EFFORT.id()));
        }
        for (final Brand brand : Brand.values()) {
            if (in.get(brand.id()) instanceof Config section) {
                final Provider all = provider(section, brand.id());
                moved |= ring != null && !all.key().isEmpty();
                shared.put(brand, moved(all, brand.id()));
                sharing(brand, Boolean.TRUE.equals(section.get(SAME)));
                for (final AgentModel model : brand.models()) {
                    if (section.get(model.id()) instanceof Config one) {
                        final Provider own = provider(one, model.id());
                        moved |= ring != null && !own.key().isEmpty();
                        models.put(model.id(), moved(own, model.id()));
                    }
                }
            }
        }
        return moved;
    }

    /* One that stood in the file with its key is taken with it; with none, the key kept for it stays as it is. */
    private Provider moved(final Provider read, final String slot) {
        return read.key().isEmpty() ? read : apart(read, slot);
    }

    private int number(final Config in, final String name, final int otherwise) {
        return Math.clamp(tokens(in, name, otherwise), 0, MOST_QUESTIONS);
    }

    private long tokens(final Config in, final String name, final long otherwise) {
        final Object said = in.get(name);
        if (said == null) {
            return otherwise;
        }
        try {
            // A number in quotes, as every other value there has them, is that number.
            final long read = said instanceof Number many ? many.longValue()
                    : Long.parseLong(said.toString().strip().replace("_", ""));
            return Math.max(0L, read);
        } catch (final NumberFormatException noNumber) {
            wrong(name + " = " + said + " is no number, so it is " + otherwise);
            return otherwise;
        }
    }

    private Provider provider(final Config in, final String of) {
        final String format = text(in, FORMAT);
        final Optional<WireFormat> known = WireFormat.named(format);
        if (known.isEmpty() && !format.isBlank()) {
            wrong(of + "'s format = " + format + " is none of anthropic and openai, so it is anthropic");
        }
        return new Provider(known.orElse(WireFormat.ANTHROPIC), text(in, URL), text(in, KEY), text(in, MODEL),
                text(in, PICTURES));
    }

    /* Says of each provider half set what is missing, and of each that would send a key for anybody to read. */
    private void check() {
        for (final Brand brand : Brand.values()) {
            check(shared(brand), brand.id());
            brand.models().forEach(model -> check(own(model), model.id()));
        }
    }

    private void check(final Provider provider, final String of) {
        if (provider.url().isEmpty() && provider.model().isEmpty()) {
            if (!provider.key().isEmpty()) {
                wrong(of + " has a key and no address");
            }
        } else if (Endpoint.problem(provider.url()).isPresent()) {
            wrong(of + "'s url is no address of a service");
        } else if (provider.model().isEmpty()) {
            wrong(of + " has an address and no model");
        } else if (!provider.key().isEmpty() && Endpoint.inTheClear(provider.url())) {
            wrong(of + "'s url is not encrypted (http), so its key is never sent and nothing answers");
        }
    }

    private void wrong(final String what) {
        wrong.add(what);
        LOGGER.warn("{}: {}", file.name(), what);
    }

    private static String text(final Config in, final String key) {
        return in.get(key) instanceof String found ? found : "";
    }

    private CommentedConfig written() {
        final CommentedConfig out = kept == null ? empty() : CommentedConfig.copy(kept);
        final String head = String.join("\n", side.head) + "\n\n";
        if (side == Side.PLAYER) {
            // A yes said here says nothing: it came with whatever this file came with.
            out.remove("accepted");
            out.set(AUTOPILOT, autopilot);
            out.setComment(AUTOPILOT, head + " The model that answers what Frames 12's Autopilot has no command for, as"
                    + " \"ode\"; empty for whichever is within reach, \"off\" for none.");
        } else {
            out.set(QUESTIONS, questionsAnHour);
            out.setComment(QUESTIONS, head + " How many questions an hour each player asks with your keys, 0 to "
                    + MOST_QUESTIONS + ". One question may take many requests of the provider: up to "
                    + QuestionLimit.STEPS + " of them count as one.");
            out.set(TOKENS, tokensAnHour);
            out.setComment(TOKENS, " How many tokens an hour one player's questions take, what is sent and what is"
                    + " answered together; 0 for no limit. This is what bounds what a player costs you.");
            out.set(ALL_TOKENS, allTokensAnHour);
            out.setComment(ALL_TOKENS, " The same for all the players together; 0 for no limit.");
            out.set(EFFORT, mostEffort.id());
            out.setComment(EFFORT, " The hardest an agent tries with your keys, whatever its player picked: how long"
                    + " it thinks, and how many second looks it takes over what it did: \"low\","
                    + " \"medium\", \"high\", \"extra\" or \"max\". Each costs more than the one before.");
            out.set(STEPS, mostSteps);
            out.setComment(STEPS, " How many times one question may ask your provider before it has to end, 0 for as"
                    + " often as it takes. Each thing an agent does is a step: this is for whoever pays for the key.");
            out.set(AUTO, auto);
            out.setComment(AUTO, " Whether players may set an agent to its auto mode here, in which it goes on by"
                    + " itself and asks before next to nothing, whoever's keys answer. It still asks before it touches"
                    + " a system's own files, goes to another machine or leaves an agent at work.");
            out.set(WAKES, wakesAnHour);
            out.setComment(WAKES, " How many times an hour each deployed agent wakes at most, whoever's keys"
                    + " answer for it; 0 for none to work on this server.");
        }
        out.set(VERSIONED, VERSION);
        out.setComment(VERSIONED, " Which form of this file it is; the mod's own.");
        for (final Brand brand : Brand.values()) {
            final CommentedConfig section = out.get(brand.id()) instanceof CommentedConfig there ? there : empty();
            section.set(SAME, sharing.contains(brand));
            section.setComment(SAME, " Whether the provider here answers for all of " + brand.shown() + "'s models;"
                    + " otherwise each has its own below.");
            write(section, shared.getOrDefault(brand, Provider.NONE), brand);
            section.setComment(FORMAT, " How the provider is spoken to: \"anthropic\" or \"openai\".");
            section.setComment(URL, " Where it is: \"https://api.example.com\", or \"http://localhost:11434\" for one"
                    + " on your own machine.");
            section.setComment(MODEL, " The provider's own name for the model that answers.");
            if (side == Side.SERVER) {
                section.setComment(KEY, " Its key, or \"env:JSAGENTS_\" and the rest of a name, for one kept in that"
                        + " variable of the machine's environment.");
            }
            for (final AgentModel model : brand.models()) {
                final CommentedConfig one = section.get(model.id()) instanceof CommentedConfig there ? there : empty();
                write(one, models.getOrDefault(model.id(), Provider.NONE), brand);
                section.set(model.id(), one);
            }
            out.set(brand.id(), section);
        }
        return out;
    }

    private void write(final CommentedConfig out, final Provider provider, final Brand brand) {
        out.set(FORMAT, provider.format().id());
        out.set(URL, provider.url());
        if (side == Side.SERVER) {
            out.set(KEY, provider.key());
        } else {
            out.remove(KEY);
        }
        out.set(MODEL, provider.model());
        if (brand == Brand.GFT) {
            out.set(PICTURES, provider.pictureModel());
        }
    }

    private static CommentedConfig empty() {
        return CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
    }
}
