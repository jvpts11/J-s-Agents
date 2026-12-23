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
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.WireFormat;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Which real provider stands behind each in-game model, in a file of the machine it is on: the player's own, or the
 * server's. It holds keys, so nothing of it is ever sent to anybody: not the player's to the server, nor the server's
 * to a player. That is why it is a file of its own, and not one of the settings a server hands to who joins.
 */
public final class ProviderBook {

    private final Path file;
    private final Side side;
    private final Map<String, Provider> models = new LinkedHashMap<>();
    private final Map<Brand, Provider> shared = new EnumMap<>(Brand.class);
    private final Set<Brand> sharing = EnumSet.noneOf(Brand.class);
    private boolean accepted;
    private String autopilot = "";
    private int questionsAnHour = QUESTIONS_AN_HOUR;
    private int wakesAnHour = WAKES_AN_HOUR;
    private Effort mostEffort = MOST_EFFORT;

    /** How many questions an hour a player asks with the server's keys, unless the server says otherwise. */
    public static final int QUESTIONS_AN_HOUR = 30;
    /** The most a server may set it to. */
    public static final int MOST_QUESTIONS = 10_000;
    /** How many times an hour one deployed agent wakes at most, unless the server says otherwise. */
    public static final int WAKES_AN_HOUR = 30;
    private static final Effort MOST_EFFORT = Effort.HIGH;

    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");
    private static final String FORMAT = "format";
    private static final String URL = "url";
    private static final String KEY = "key";
    private static final String MODEL = "model";
    private static final String PICTURES = "picture_model";
    private static final String SAME = "same_for_all";
    private static final String NEVER_TELL = " It holds your keys: give this file to nobody.";

    /** Whose keys they are. */
    public enum Side {

        /** One player's, on their own machine. */
        PLAYER("jsagents-client.toml", List.of(
                " The providers behind the agents' models, for the player of this machine." + NEVER_TELL,
                " The game's own screen for this is easier: open an agent's program and choose Providers.")),
        /** A server's, which serve every player with none of their own. */
        SERVER("jsagents-server.toml", List.of(
                " The providers that answer the players who set none of their own." + NEVER_TELL,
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

    public ProviderBook(final Path folder, final Side side) {
        this.file = folder.resolve(side.file());
        this.side = side;
    }

    /** Reads the file, or writes an empty one where there is none. A file that does not read is left as it is. */
    public synchronized void load() {
        if (Files.notExists(file)) {
            save();
            return;
        }
        try {
            take(new TomlParser().parse(new StringReader(Files.readString(file, StandardCharsets.UTF_8))));
        } catch (final IOException | ParsingException unread) {
            // What it says may be a key, so only where it went wrong is told, never what stands there.
            LOGGER.error("{} does not read as a settings file, so no provider is taken from it", file.getFileName());
            clear();
        }
    }

    /** Writes the file whole, or leaves the old one: a machine that goes off midway loses nothing. */
    public synchronized void save() {
        final Path fresh = file.resolveSibling(file.getFileName() + ".new");
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.deleteIfExists(fresh);
            create(fresh);
            Files.writeString(fresh, written(), StandardCharsets.UTF_8);
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (final IOException unwritten) {
            LOGGER.error("could not write {}: {}", file.getFileName(), unwritten.getClass().getSimpleName());
        }
    }

    /** The provider that answers for {@code model}: its agent's, when all of its models share one, or its own. */
    public synchronized Provider of(final AgentModel model) {
        return sharing.contains(model.brand()) ? shared(model.brand()) : own(model);
    }

    /** The provider set for that model alone. */
    public synchronized Provider own(final AgentModel model) {
        return models.getOrDefault(model.id(), Provider.NONE);
    }

    public synchronized void own(final AgentModel model, final Provider provider) {
        models.put(model.id(), provider);
    }

    /** The provider set for every model of that agent. */
    public synchronized Provider shared(final Brand brand) {
        return shared.getOrDefault(brand, Provider.NONE);
    }

    public synchronized void shared(final Brand brand, final Provider provider) {
        shared.put(brand, provider);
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

    /** Whether the player was told what leaves the game, and where to, and said yes to it. */
    public synchronized boolean accepted() {
        return accepted;
    }

    public synchronized void accepted(final boolean yes) {
        accepted = yes;
    }

    /** The model that answers what Frames 12's Autopilot cannot, by its id; empty for whichever is within reach. */
    public synchronized String autopilot() {
        return autopilot;
    }

    public synchronized void autopilot(final String model) {
        autopilot = model;
    }

    /** How many questions an hour each player asks with this server's keys. */
    public synchronized int questionsAnHour() {
        return questionsAnHour;
    }

    /** How many times an hour one deployed agent wakes at most; 0 when none may work here. */
    public synchronized int wakesAnHour() {
        return wakesAnHour;
    }

    /** The hardest an agent tries with this book's keys. */
    public synchronized Effort mostEffort() {
        return mostEffort;
    }

    private void clear() {
        models.clear();
        shared.clear();
        sharing.clear();
        accepted = false;
        autopilot = "";
        questionsAnHour = QUESTIONS_AN_HOUR;
        wakesAnHour = WAKES_AN_HOUR;
        mostEffort = MOST_EFFORT;
    }

    private void take(final Config in) {
        clear();
        accepted = Boolean.TRUE.equals(in.get("accepted"));
        autopilot = in.get("autopilot") instanceof String named ? named : "";
        if (in.get("questions_an_hour") instanceof Number many) {
            questionsAnHour = Math.clamp(many.longValue(), 0, MOST_QUESTIONS);
        }
        if (in.get("wakes_an_hour") instanceof Number many) {
            wakesAnHour = Math.clamp(many.longValue(), 0, MOST_QUESTIONS);
        }
        mostEffort = in.get("most_effort") instanceof String named ? Effort.of(named).orElse(MOST_EFFORT) : MOST_EFFORT;
        for (final Brand brand : Brand.values()) {
            if (in.get(brand.id()) instanceof Config section) {
                shared.put(brand, provider(section));
                sharing(brand, Boolean.TRUE.equals(section.get(SAME)));
                for (final AgentModel model : brand.models()) {
                    if (section.get(model.id()) instanceof Config one) {
                        models.put(model.id(), provider(one));
                    }
                }
            }
        }
    }

    private static Provider provider(final Config in) {
        return new Provider(WireFormat.named(text(in, FORMAT)).orElse(WireFormat.ANTHROPIC), text(in, URL),
                text(in, KEY), text(in, MODEL), text(in, PICTURES));
    }

    private static String text(final Config in, final String key) {
        return in.get(key) instanceof String found ? found : "";
    }

    private String written() {
        final CommentedConfig out = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
        if (side == Side.PLAYER) {
            out.set("accepted", accepted);
            out.setComment("accepted", String.join("\n", side.head) + "\n\n Whether you were told what leaves the"
                    + " game, and where it goes, and said yes. Until then nothing does.");
            out.set("autopilot", autopilot);
            out.setComment("autopilot", " The model that answers what Frames 12's Autopilot has no command for, as"
                    + " \"ode\"; empty for whichever is within reach.");
        } else {
            out.set("questions_an_hour", questionsAnHour);
            out.setComment("questions_an_hour", String.join("\n", side.head) + "\n\n How many questions an hour each"
                    + " player asks with your keys, 0 to " + MOST_QUESTIONS + ".");
            out.set("most_effort", mostEffort.id());
            out.setComment("most_effort", " The hardest an agent tries with your keys, whatever its player picked:"
                    + " \"low\", \"medium\", \"high\", \"extra\" or \"max\". Each costs more than the one before.");
            out.set("wakes_an_hour", wakesAnHour);
            out.setComment("wakes_an_hour", " How many times an hour each deployed agent wakes at most, whoever's keys"
                    + " answer for it; 0 for none to work on this server.");
        }
        for (final Brand brand : Brand.values()) {
            final CommentedConfig section = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
            section.set(SAME, sharing.contains(brand));
            section.setComment(SAME, " Whether the provider here answers for all of " + brand.shown() + "'s models;"
                    + " otherwise each has its own below.");
            write(section, shared(brand), brand);
            section.setComment(FORMAT, " How the provider is spoken to: \"anthropic\" or \"openai\".");
            section.setComment(URL, " Where it is: \"https://api.example.com\", or \"http://localhost:11434\" for one"
                    + " on your own machine.");
            section.setComment(MODEL, " The provider's own name for the model that answers.");
            for (final AgentModel model : brand.models()) {
                final CommentedConfig one = CommentedConfig.of(LinkedHashMap::new, TomlFormat.instance());
                write(one, own(model), brand);
                section.set(model.id(), one);
            }
            out.set(brand.id(), section);
        }
        final StringWriter text = new StringWriter();
        final TomlWriter writer = new TomlWriter();
        writer.setIndent("");
        writer.write(out, text);
        return text.toString();
    }

    private static void write(final CommentedConfig out, final Provider provider, final Brand brand) {
        out.set(FORMAT, provider.format().id());
        out.set(URL, provider.url());
        out.set(KEY, provider.key());
        out.set(MODEL, provider.model());
        if (brand == Brand.GFT) {
            out.set(PICTURES, provider.pictureModel());
        }
    }

    /* Made for its owner's eyes alone where the machine knows of such a thing, before a key is in it. */
    private static void create(final Path fresh) throws IOException {
        try {
            Files.createFile(fresh, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        } catch (final UnsupportedOperationException notPosix) {
            Files.createFile(fresh);
        }
    }

    /** The ids of the models this book has a provider ready for. */
    public synchronized List<String> ready() {
        return AgentModels.ALL.stream().filter(model -> of(model).ready()).map(AgentModel::id).toList();
    }
}
