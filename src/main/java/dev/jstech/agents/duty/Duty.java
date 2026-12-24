/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.duty;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.jstech.agents.act.CommandWords;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.text.Plain;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * What an agent left to work on its own is there for: what it does, what wakes it, and what it may do without asking,
 * which is all its player agreed to when it was deployed.
 *
 * @param id           which it is, chosen by the game of the player who deploys it
 * @param name         what the other agents write to it by
 * @param instructions what it does each time it wakes
 * @param every        how many minutes pass between one time and the next, 0 to never wake by the clock
 * @param hears        whose letters it wakes for
 * @param commands     the commands it may type, by the words {@code CommandWords} knows them by
 * @param folders      the folders it may read and write in besides its own
 * @param model        the model it runs on, by its id
 * @param effort       how hard it tries
 * @param computer     the computer it works on, by its name on the network; empty for the one it is deployed from
 * @param byServer     whether the server's provider may answer for it while its player's cannot; what it reads and
 *                     writes goes there then
 */
public record Duty(UUID id, String name, String instructions, int every, Hears hears, List<String> commands,
                   List<String> folders, String model, Effort effort, String computer, boolean byServer) {

    /** A day of the player's, the longest it sleeps. */
    public static final int LONGEST = 1_440;
    private static final int MOST_INSTRUCTIONS = 6_000;
    private static final int MOST_LEAVE = 32;
    private static final int MOST_WORD = 256;
    /** What one may be called. */
    public static final Pattern NAME = Pattern.compile("[a-z0-9](?:[a-z0-9-]{0,30}[a-z0-9])?");
    /* The statement that hands things to another network, without the network it hands them to. */
    private static final String SEND = "iql send";
    private static final Pattern ROOT = Pattern.compile("/|~|[A-Za-z]:/?");

    public Duty {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(instructions, "instructions");
        Objects.requireNonNull(hears, "hears");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(effort, "effort");
        Objects.requireNonNull(computer, "computer");
        commands = List.copyOf(commands);
        folders = List.copyOf(folders);
    }

    /** What is wrong with it, said to the model that asked for it; empty when nothing is. Asked as it is deployed. */
    public Optional<String> wrong() {
        if (!NAME.matcher(name).matches()) {
            return Optional.of("Its name has to be small letters, digits and hyphens, 32 at most, as stock-keeper.");
        }
        if (AgentModels.ALL.stream().anyMatch(each -> each.brand().id().equals(name))) {
            return Optional.of("That is the name of an agent every computer has. Pick one that says what it does.");
        }
        if (instructions.isBlank() || instructions.length() > MOST_INSTRUCTIONS || !Plain.isVisible(instructions)) {
            return Optional.of("Its instructions have to say what it does, in plain text of " + MOST_INSTRUCTIONS
                    + " letters at most.");
        }
        if (every < 0 || every > LONGEST) {
            return Optional.of("It wakes every 1 to " + LONGEST + " minutes, or 0 to never wake by the clock.");
        }
        if (every == 0 && hears == Hears.NOBODY) {
            return Optional.of("Nothing would ever wake it: give it a number of minutes, or let it take letters.");
        }
        return leave().or(() -> AgentModels.of(model).isEmpty() ? Optional.of("There is no such model.")
                : Optional.empty());
    }

    /* What is wrong with what it may do. */
    private Optional<String> leave() {
        if (commands.stream().anyMatch(CommandWords::tooWide)) {
            return Optional.of("A leave as wide as \"iql\" alone, or as a command that runs others, would let it do"
                    + " anything. Name the statements its work takes by their verbs: \"iql query\" to look, \"iql"
                    + " craft\", \"iql send 'Base B'\".");
        }
        if (commands.stream().anyMatch(each -> each.strip().equalsIgnoreCase(SEND))) {
            return Optional.of("Name the network it may send to: \"iql send 'Base B'\", with the name list_agents"
                    + " gives.");
        }
        final boolean tooLong = commands.stream().anyMatch(each -> each.length() > MOST_WORD)
                || folders.stream().anyMatch(each -> each.length() > MOST_WORD);
        if (commands.size() > MOST_LEAVE || folders.size() > MOST_LEAVE || tooLong) {
            return Optional.of("That is too long a list of what it may do.");
        }
        return folders.stream().anyMatch(each -> ROOT.matcher(Paths.tidy(each)).matches())
                ? Optional.of("A whole disk is too much to leave it. Name the folders its work is in.")
                : Optional.empty();
    }

    /** Whether this version of the mod has what it takes to work: a name it is written to by, and its model. */
    public boolean known() {
        return NAME.matcher(name).matches() && AgentModels.of(model).isPresent();
    }

    /** The model it runs on. */
    public AgentModel runsOn() {
        return AgentModels.of(model).orElseThrow();
    }

    /** The same one, on another computer. */
    public Duty at(final String other) {
        return new Duty(id, name, instructions, every, hears, commands, folders, model, effort, other, byServer);
    }

    /** It as JSON, for the wire and for the world's own files. */
    public JsonObject json() {
        final JsonObject out = new JsonObject();
        out.addProperty("id", id.toString());
        out.addProperty("name", name);
        out.addProperty("instructions", instructions);
        out.addProperty("every", every);
        out.addProperty("hears", hears.id());
        out.add("commands", array(commands));
        out.add("folders", array(folders));
        out.addProperty("model", model);
        out.addProperty("effort", effort.id());
        out.addProperty("computer", computer);
        out.addProperty("by_server", byServer);
        return out;
    }

    /**
     * The one such a text holds, or empty when it holds none. What it does not say is as little as it can be: no
     * letters, no commands, no folders.
     */
    public static Optional<Duty> read(final String json) {
        if (Nesting.isDeep(json)) {
            return Optional.empty();
        }
        try {
            final JsonObject in = JsonParser.parseString(json).getAsJsonObject();
            return Optional.of(new Duty(UUID.fromString(in.get("id").getAsString()), text(in, "name"),
                    text(in, "instructions"), in.has("every") ? in.get("every").getAsInt() : 0,
                    Hears.of(text(in, "hears")).orElse(Hears.NOBODY), list(in.get("commands")),
                    list(in.get("folders")), text(in, "model"), Effort.of(text(in, "effort")).orElse(Effort.MEDIUM),
                    text(in, "computer"), in.has("by_server") && in.get("by_server").getAsBoolean()));
        } catch (final JsonParseException | IllegalStateException | IllegalArgumentException | ClassCastException
                       | UnsupportedOperationException | NullPointerException spoiled) {
            return Optional.empty();
        }
    }

    private static String text(final JsonObject in, final String key) {
        final JsonElement found = in.get(key);
        return found == null ? "" : found.getAsString();
    }

    private static JsonArray array(final List<String> of) {
        final JsonArray out = new JsonArray();
        of.forEach(out::add);
        return out;
    }

    private static List<String> list(final JsonElement of) {
        final List<String> out = new ArrayList<>();
        if (of != null) {
            of.getAsJsonArray().forEach(each -> out.add(each.getAsString()));
        }
        return out;
    }
}
