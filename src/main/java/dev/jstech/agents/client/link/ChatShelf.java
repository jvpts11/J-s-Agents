/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.TalkJson;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * An agent's chats and projects on the disk of the computer it is on, in a folder of its own in the person's: anybody
 * who sits at the computer finds them there, and they are gone with the disk.
 */
public final class ChatShelf {

    private final ComputerLink link;
    private final Brand brand;
    private final List<Chat> chats = new ArrayList<>();
    private final List<Project> projects = new ArrayList<>();
    /* What each part of a chat held when it was last written, so only the parts that changed are written again. */
    private final Map<String, String> written = new HashMap<>();
    /* What this shelf changed or let go since it last wrote its list: of anything else, what the file says stands. */
    private final Set<String> touched = new HashSet<>();
    private final Set<String> gone = new HashSet<>();
    private String model = "";
    private String effort = "";
    private boolean asked;
    private boolean read;
    private boolean writing;
    private boolean owed;
    private int tries;

    /* A file of a computer holds little more than this. */
    private static final int MOST_PART = 30_000;
    private static final int MOST_LINE = 28_000;
    private static final int MOST_CHATS = 40;
    private static final int MOST_PROJECTS = 20;
    /** The most letters a project's instructions have: the list of all there is goes in one file of the computer. */
    public static final int MOST_INSTRUCTIONS = 1_000;
    private static final int TRIES = 3;

    /**
     * A chat kept.
     *
     * @param id      the name of its files
     * @param title   what it is about, from the first thing asked
     * @param project the project it is in, or empty
     * @param when    when it was last gone on with, in the player's own time
     * @param parts   how many files it takes
     */
    public record Chat(String id, String title, String project, long when, int parts) {
    }

    /** A project: a folder of the computer, and what the agent keeps to in it. */
    public record Project(String name, String folder, String instructions) {
    }

    public ChatShelf(final ComputerLink link, final Brand brand) {
        this.link = link;
        this.brand = brand;
    }

    /** Reads what is there, once the computer has said where its folders are; called as often as one likes. */
    public void open() {
        if (!asked && link.standing().isPresent()) {
            asked = true;
            link.work(DoWork.Kind.READ, index(), "", null, done -> {
                if (ComputerLink.unanswered(done)) {
                    // Nobody said there is none: it is asked again, so an empty list is never written over a full one.
                    asked = false;
                    return;
                }
                if (done.ok()) {
                    take(done.text());
                }
                read = true;
                if (owed) {
                    keepIndex();
                }
            });
        }
    }

    /** Whether what is there was read. */
    public boolean ready() {
        return read;
    }

    /** The chats, the last gone on with first. */
    public List<Chat> chats() {
        return List.copyOf(chats);
    }

    public List<Project> projects() {
        return List.copyOf(projects);
    }

    /** Whether there is room for one project more. */
    public boolean takesProjects() {
        return projects.size() < MOST_PROJECTS;
    }

    /** The project of that name. */
    public Optional<Project> project(final String name) {
        return projects.stream().filter(each -> each.name().equals(name)).findFirst();
    }

    /** The model picked last, by its id, or empty. */
    public String model() {
        return model;
    }

    public void model(final String picked) {
        if (!model.equals(picked)) {
            model = picked;
            keepIndex();
        }
    }

    /** How hard it was last picked to try, by its name, or empty. */
    public String effort() {
        return effort;
    }

    public void effort(final String picked) {
        if (!effort.equals(picked)) {
            effort = picked;
            keepIndex();
        }
    }

    /** Adds a project, or changes the one of its name. */
    public void keep(final Project project) {
        final int at = projects.indexOf(project(project.name()).orElse(null));
        if (at < 0) {
            projects.add(project);
        } else {
            projects.set(at, project);
        }
        touched.add(project.name());
        gone.remove(project.name());
        keepIndex();
    }

    /** Forgets a project; its folder and its chats stay. */
    public void forget(final Project project) {
        projects.remove(project);
        gone.add(project.name());
        keepIndex();
    }

    /** Hands {@code then} what was said in a chat; nothing at all when its files are gone. */
    public void read(final Chat chat, final Consumer<List<Message>> then) {
        final List<Message> out = new ArrayList<>();
        read(chat, 0, out, then);
    }

    /** Keeps a chat as it stands, under that title, in that project. */
    public void keep(final String id, final String title, final String project, final long when,
                     final List<Message> messages) {
        final List<String> parts = parts(messages);
        for (int at = 0; at < parts.size(); at++) {
            final String path = path(id, at);
            if (!parts.get(at).equals(written.put(path, parts.get(at)))) {
                link.work(DoWork.Kind.KEEP, path, parts.get(at), null, done -> { });
            }
        }
        chats.removeIf(each -> each.id().equals(id));
        chats.addFirst(new Chat(id, title, project, when, parts.size()));
        touched.add(id);
        while (chats.size() > MOST_CHATS) {
            delete(chats.getLast());
        }
        keepIndex();
    }

    /** Deletes a chat and its files. */
    public void delete(final Chat chat) {
        chats.remove(chat);
        gone.add(chat.id());
        for (int at = 0; at < chat.parts(); at++) {
            written.remove(path(chat.id(), at));
            link.work(DoWork.Kind.DELETE, path(chat.id(), at), "", null, done -> { });
        }
        keepIndex();
    }

    /** The folder the agent keeps its things in, named as such programs name theirs. */
    public String folder() {
        final String home = link.standing().map(standing -> standing.home()).orElse("");
        return (home.endsWith("/") ? home : home + "/") + "." + brand.id();
    }

    private void read(final Chat chat, final int part, final List<Message> so, final Consumer<List<Message>> then) {
        if (part >= chat.parts()) {
            then.accept(so);
            return;
        }
        link.work(DoWork.Kind.READ, path(chat.id(), part), "", null, done -> {
            if (done.ok()) {
                written.put(path(chat.id(), part), done.text());
                done.text().lines().forEach(line -> TalkJson.read(line).ifPresent(so::add));
            }
            read(chat, part + 1, so, then);
        });
    }

    private String path(final String id, final int part) {
        return folder() + "/chats/" + id + "-" + part + ".jsonl";
    }

    /* A chat's messages, one a line, as many to a file as one holds. */
    private static List<String> parts(final List<Message> messages) {
        final List<String> out = new ArrayList<>();
        final StringBuilder part = new StringBuilder();
        for (final Message message : messages) {
            final String line = TalkJson.line(message);
            // One message too long for a file of its own is left out rather than cut into something that does not read.
            if (line.length() <= MOST_LINE) {
                if (part.length() + line.length() > MOST_PART) {
                    out.add(part.toString());
                    part.setLength(0);
                }
                part.append(line).append('\n');
            }
        }
        out.add(part.toString());
        return out;
    }

    /*
     * Writes the list of what there is. Another window of the agent, or another player at the same computer, may have
     * written it since: it is read again first, what they added is taken in, and it is written only if it still is as
     * it was read.
     */
    private void keepIndex() {
        if (!read || writing) {
            owed = true;
            return;
        }
        owed = false;
        writing = true;
        link.work(DoWork.Kind.READ, index(), "", null, had -> {
            if (had.ok()) {
                take(had.text());
            }
            final Set<String> told = Set.copyOf(touched);
            link.work(DoWork.Kind.WRITE, index(), said(), had.ok() ? had.text() : null, done -> {
                writing = false;
                if (done.ok()) {
                    touched.removeAll(told);
                }
                // Asked for again meanwhile, or written by somebody in between: once more, from what stands there now.
                if (owed || !done.ok() && !ComputerLink.unanswered(done) && tries++ < TRIES) {
                    keepIndex();
                } else {
                    tries = 0;
                }
            });
        });
    }

    private String index() {
        return folder() + "/index.json";
    }

    private String said() {
        final JsonObject out = new JsonObject();
        out.addProperty("model", model);
        out.addProperty("effort", effort);
        final JsonArray all = new JsonArray();
        for (final Chat chat : chats) {
            final JsonObject one = new JsonObject();
            one.addProperty("id", chat.id());
            one.addProperty("title", chat.title());
            one.addProperty("project", chat.project());
            one.addProperty("when", chat.when());
            one.addProperty("parts", chat.parts());
            all.add(one);
        }
        out.add("chats", all);
        final JsonArray folders = new JsonArray();
        for (final Project project : projects) {
            final JsonObject one = new JsonObject();
            one.addProperty("name", project.name());
            one.addProperty("folder", project.folder());
            one.addProperty("instructions", project.instructions());
            folders.add(one);
        }
        out.add("projects", folders);
        return out.toString();
    }

    /* What the file says of a chat or a project stands, unless this shelf changed it or let it go since. */
    private void take(final Chat chat) {
        if (!gone.contains(chat.id()) && !touched.contains(chat.id())) {
            chats.removeIf(each -> each.id().equals(chat.id()));
            chats.add(chat);
        }
    }

    private void take(final Project project) {
        if (!gone.contains(project.name()) && !touched.contains(project.name())) {
            final int at = projects.indexOf(project(project.name()).orElse(null));
            if (at < 0) {
                projects.add(project);
            } else {
                projects.set(at, project);
            }
        }
    }

    /* Whoever sits at the computer may have written in the file, so what does not read of it is passed over. */
    private void take(final String text) {
        try {
            final JsonObject in = JsonParser.parseString(text).getAsJsonObject();
            model = model.isEmpty() ? said(in, "model") : model;
            effort = effort.isEmpty() ? said(in, "effort") : effort;
            if (in.get("chats") instanceof JsonArray all) {
                for (final JsonElement each : all) {
                    final JsonObject one = each.getAsJsonObject();
                    // An id is part of a path: one that is anything but a plain name is none this program wrote.
                    if (said(one, "id").matches("[0-9a-f-]{8,40}")) {
                        take(new Chat(said(one, "id"), said(one, "title"), said(one, "project"),
                                one.get("when").getAsLong(), Math.clamp(one.get("parts").getAsLong(), 1, 99)));
                    }
                }
            }
            if (in.get("projects") instanceof JsonArray all) {
                for (final JsonElement each : all) {
                    final JsonObject one = each.getAsJsonObject();
                    take(new Project(said(one, "name"), said(one, "folder"), said(one, "instructions")));
                }
            }
            chats.sort(Comparator.comparingLong(Chat::when).reversed());
        } catch (final JsonParseException | IllegalStateException | UnsupportedOperationException
                       | NullPointerException | NumberFormatException spoiled) {
            // What was read before it stays.
        }
    }

    private static String said(final JsonObject in, final String key) {
        final JsonElement found = in.get(key);
        return found != null && found.isJsonPrimitive() ? found.getAsString() : "";
    }
}
