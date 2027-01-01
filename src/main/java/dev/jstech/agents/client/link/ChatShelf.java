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
import com.google.gson.JsonPrimitive;
import dev.jstech.agents.act.Paths;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.talk.Message;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.talk.TalkJson;
import dev.jstech.agents.text.Plain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * An agent's chats and projects on the disk of the computer it is on, in a folder of its own in the person's: anybody
 * who sits at the computer finds the files there, and they are gone with the disk. Since anybody may write in them, each
 * carries the seal of the player whose game kept it: what does not is shown, and is no word of this player's.
 */
public final class ChatShelf {

    private final ComputerLink link;
    private final Brand brand;
    private final List<Chat> chats = new ArrayList<>();
    private final List<Project> projects = new ArrayList<>();
    /* What each part of a chat holds as it was last read or written, so only the parts that changed are written again. */
    private final Map<String, String> written = new HashMap<>();
    /* The chats being written, each with what is to be written after, if anything. */
    private final Map<String, Optional<Saving>> saving = new HashMap<>();
    /* The ones the computer did not take, to be written once more. */
    private final Map<String, Saving> owing = new LinkedHashMap<>();
    /* What this shelf changed or let go since it last wrote its list: of anything else, what the file says stands. */
    private final Set<String> touched = new HashSet<>();
    private final Set<String> gone = new HashSet<>();
    /* The list as it was read, so that what a later version of the mod put there goes back as it was. */
    private JsonObject file = new JsonObject();
    @Nullable
    private Pick pick;
    private boolean later;
    private boolean asked;
    private boolean read;
    private boolean writing;
    private boolean owed;
    private int tries;
    private int triedAt;
    private Runnable onRefused = () -> { };

    /* A file of a computer holds little more than this. */
    private static final int MOST_PART = 30_000;
    private static final int MOST_LINE = 28_000;
    private static final int MOST_PARTS = 99;
    private static final int MOST_CHATS = 40;
    private static final int MOST_PROJECTS = 20;
    /** The most letters a project's instructions have: the list of all there is goes in one file of the computer. */
    public static final int MOST_INSTRUCTIONS = 1_000;
    private static final int MOST_NAME = 60;
    private static final int MOST_PRESSED = 999_999;
    private static final int TRIES = 3;
    private static final int AGAIN = 200;
    /* An id is part of a path: one that is anything but a plain name is none this program wrote. */
    private static final Pattern ID = Pattern.compile("[0-9a-f-]{8,40}");
    private static final int FORMAT = 1;
    private static final String FORM = "format";
    private static final String SEAL = "seal";
    private static final String CHATS = "chats";
    private static final String PROJECTS = "projects";
    private static final String PICKS = "picks";

    /**
     * A chat kept.
     *
     * @param id      the name of its files
     * @param title   what it is about, from the first thing asked
     * @param project the project it is in, or empty
     * @param when    when it was last gone on with, in the player's own time
     * @param parts   how many files it takes
     * @param by      whose it is, by their id; empty when nobody said
     * @param folder  the folder it was held in, or empty where nobody said
     * @param pressed how many times it was pressed into the agent's memory
     * @param halfway whether something in it was left half done: the agent was at work as it was last kept, or a goal of
     *                it is not reached yet
     */
    public record Chat(String id, String title, String project, long when, int parts, String by, String folder,
                       int pressed, boolean halfway) {

        private Chat in(final String other) {
            return new Chat(id, title, other, when, parts, by, folder, pressed, halfway);
        }

        private Chat under(final String other, final int files) {
            return new Chat(other, title, project, when, files, by, folder, pressed, halfway);
        }
    }

    /**
     * A project: a folder of the computer, and what the agent keeps to in it.
     *
     * @param own whether it stands as this player saved it. One that does not may say anything: its folder is not read
     *            without asking, and what it has the agent keep to is left out, until the player saved it themselves
     */
    public record Project(String name, String folder, String instructions, boolean own) {

        public Project(final String name, final String folder, final String instructions) {
            this(name, folder, instructions, true);
        }
    }

    /**
     * What was said in a chat.
     *
     * @param own   whether every word of it is as this player's game kept it
     * @param whole whether all of it was read: one that was not is never written over
     * @param goal  the goal kept with it, as this player's own game wrote it; empty for none
     */
    public record Kept(List<Message> messages, boolean own, boolean whole, String goal) {
    }

    /**
     * How a conversation stands as it is kept.
     *
     * @param title   what it is called
     * @param project the project it is in, or empty
     * @param folder  the folder it is held in
     * @param pressed how many times it was pressed into the agent's memory by now
     * @param halfway whether something in it is not done yet
     * @param goal    the goal it has, as a text, or empty
     */
    public record Held(String title, String project, String folder, int pressed, boolean halfway, String goal) {
    }

    /** The model a player picked last here, and how hard it was to try. */
    private record Pick(String model, String effort) {
    }

    /** A chat to be written, and who is told under which name it goes in the end. */
    private record Saving(Chat chat, List<Message> messages, String goal, Consumer<String> moved) {
    }

    public ChatShelf(final ComputerLink link, final Brand brand) {
        this.link = link;
        this.brand = brand;
    }

    /** Has {@code refused} run when the computer does not take a chat, its disk being full for one. */
    public ChatShelf telling(final Runnable refused) {
        onRefused = refused;
        return this;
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
        if (!owing.isEmpty() && Links.now() - triedAt >= AGAIN) {
            triedAt = Links.now();
            final List<Saving> again = List.copyOf(owing.values());
            owing.clear();
            again.forEach(this::save);
        }
    }

    /** Whether what is there was read. */
    public boolean ready() {
        return read;
    }

    /** The player's chats, the last gone on with first; another's at the same computer are that player's to see. */
    public List<Chat> chats() {
        final String me = me();
        return chats.stream().filter(each -> each.by().isEmpty() || each.by().equals(me)).toList();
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

    /** The model this player picked last, by its id, or empty. */
    public String model() {
        return pick == null ? "" : pick.model();
    }

    public void model(final String picked) {
        if (!model().equals(picked)) {
            pick = new Pick(picked, effort());
            keepIndex();
        }
    }

    /** How hard this player last picked it to try, by its name, or empty. */
    public String effort() {
        return pick == null ? "" : pick.effort();
    }

    public void effort(final String picked) {
        if (!effort().equals(picked)) {
            pick = new Pick(model(), picked);
            keepIndex();
        }
    }

    /**
     * Adds a project, or changes the one of its name; it is this player's from now on.
     *
     * @param before what it was called, for one the player gives another name: its chats go with it. Empty for none
     */
    public void keep(final Project project, final String before) {
        if (!before.isEmpty() && !before.equals(project.name())) {
            chats.replaceAll(each -> {
                if (!each.project().equals(before)) {
                    return each;
                }
                touched.add(each.id());
                return each.in(project.name());
            });
            projects.removeIf(each -> each.name().equals(before));
            touched.remove(before);
            gone.add(before);
        }
        put(new Project(project.name(), project.folder(), project.instructions(), true));
        touched.add(project.name());
        gone.remove(project.name());
        keepIndex();
    }

    /** Forgets a project; its folder and its chats stay. */
    public void forget(final Project project) {
        projects.removeIf(each -> each.name().equals(project.name()));
        touched.remove(project.name());
        gone.add(project.name());
        keepIndex();
    }

    /** Hands {@code then} what was said in a chat, as far as it could be read. */
    public void read(final Chat chat, final Consumer<Kept> then) {
        read(chat, 0, new Kept(List.of(), true, true, ""), then);
    }

    /**
     * Keeps a chat as it stands.
     *
     * @param how   what is known of it besides what was said
     * @param moved told the name it is kept under, when somebody else changed it since and it goes under a new one
     */
    public void keep(final String id, final long when, final Held how, final List<Message> messages,
                     final Consumer<String> moved) {
        final Chat chat = new Chat(id, how.title(), how.project(), when, 1, me(), how.folder(), how.pressed(),
                how.halfway());
        put(chat);
        save(new Saving(chat, messages, how.goal(), moved));
        while (chats().size() > MOST_CHATS) {
            delete(chats().getLast());
        }
    }

    /** Deletes a chat and its files. */
    public void delete(final Chat chat) {
        final int parts = Math.max(chat.parts(), chats.stream().filter(each -> each.id().equals(chat.id()))
                .mapToInt(Chat::parts).max().orElse(0));
        chats.removeIf(each -> each.id().equals(chat.id()));
        touched.remove(chat.id());
        owing.remove(chat.id());
        gone.add(chat.id());
        for (int at = 0; at < parts; at++) {
            written.remove(path(chat.id(), at));
            link.work(DoWork.Kind.DELETE, path(chat.id(), at), "", null, done -> { });
        }
        if (chat.halfway()) {
            written.putIfAbsent(goalPath(chat.id()), "");
        }
        forgetGoal(chat.id());
        keepIndex();
    }

    /** The folder the agent keeps its things in, named as such programs name theirs. */
    public String folder() {
        final String home = link.standing().map(Standing::home).orElse("");
        return (home.endsWith("/") ? home : home + "/") + "." + brand.id();
    }

    private void put(final Chat chat) {
        chats.removeIf(each -> each.id().equals(chat.id()));
        chats.addFirst(chat);
        touched.add(chat.id());
        gone.remove(chat.id());
    }

    private void put(final Project project) {
        final int at = projects.indexOf(project(project.name()).orElse(null));
        if (at < 0) {
            projects.add(project);
        } else {
            projects.set(at, project);
        }
    }

    private void read(final Chat chat, final int part, final Kept so, final Consumer<Kept> then) {
        if (part >= chat.parts() && chat.halfway()) {
            goal(chat, so, then);
            return;
        }
        if (part >= chat.parts()) {
            then.accept(so);
            return;
        }
        final String path = path(chat.id(), part);
        link.work(DoWork.Kind.READ, path, "", null, done -> {
            if (ComputerLink.unanswered(done)) {
                // The rest of it is not asked for: the chat as it is on the disk stays as it is.
                then.accept(new Kept(so.messages(), false, false, ""));
                return;
            }
            if (done.ok()) {
                written.put(path, done.text());
            }
            read(chat, part + 1, done.ok() ? with(so, chat.id(), part, done.text())
                    : new Kept(so.messages(), so.own(), false, ""), then);
        });
    }

    /* The goal kept beside it, last: one that is not as this player's game wrote it is nobody's goal here. */
    private void goal(final Chat chat, final Kept so, final Consumer<Kept> then) {
        final String path = goalPath(chat.id());
        link.work(DoWork.Kind.READ, path, "", null, done -> {
            final int first = done.text().indexOf('\n');
            if (!done.ok() || first < 0) {
                then.accept(so);
                return;
            }
            written.put(path, done.text());
            final String goal = done.text().substring(first + 1);
            final boolean own = Nesting.object(done.text().substring(0, first)).filter(head -> Links.seal().is(
                    said(head, SEAL), "goal", chat.id(), goal)).isPresent();
            then.accept(own ? new Kept(so.messages(), so.own(), so.whole(), goal) : so);
        });
    }

    /* What one more file of it says, with what the ones before it did. */
    private static Kept with(final Kept so, final String id, final int part, final String text) {
        final int first = text.indexOf('\n') + 1;
        final Optional<JsonObject> head = Nesting.object(text.substring(0, Math.max(0, first))).filter(in ->
                in.has(FORM));
        final String body = head.isPresent() ? text.substring(first) : text;
        final boolean own = head.isPresent() && Links.seal().is(said(head.get(), SEAL), "chat", id,
                Integer.toString(part), body);
        boolean whole = so.whole() && head.map(in -> number(in, FORM)).orElse(0L) <= FORMAT;
        final List<Message> out = new ArrayList<>(so.messages());
        for (final String line : body.lines().filter(each -> !each.isBlank()).toList()) {
            final Optional<Message> message = TalkJson.read(line);
            message.ifPresent(out::add);
            whole &= message.isPresent();
        }
        return new Kept(List.copyOf(out), so.own() && own, whole, "");
    }

    private String path(final String id, final int part) {
        return folder() + "/chats/" + id + "-" + part + ".jsonl";
    }

    private String goalPath(final String id) {
        return folder() + "/chats/" + id + "-goal.json";
    }

    /* The file of a goal: its seal, and it under that. */
    private static String goalFile(final String id, final String goal) {
        final JsonObject head = new JsonObject();
        head.addProperty(FORM, FORMAT);
        head.addProperty(SEAL, Links.seal().of("goal", id, goal));
        return head + "\n" + goal;
    }

    private void forgetGoal(final String id) {
        if (written.remove(goalPath(id)) != null) {
            link.work(DoWork.Kind.DELETE, goalPath(id), "", null, done -> { });
        }
    }

    /* A chat's messages, one a line, as many to a file as one holds, each file with its seal at its head. */
    private static List<String> parts(final String id, final List<Message> messages) {
        final List<String> bodies = new ArrayList<>();
        final StringBuilder part = new StringBuilder();
        for (final Message message : messages) {
            final String line = Shortened.line(message, MOST_LINE);
            if (part.length() + line.length() > MOST_PART) {
                bodies.add(part.toString());
                part.setLength(0);
            }
            part.append(line).append('\n');
        }
        bodies.add(part.toString());
        // Of a chat longer than its files are counted to, the last of it is what is gone on from.
        final List<String> last = bodies.subList(Math.max(0, bodies.size() - MOST_PARTS), bodies.size());
        final List<String> out = new ArrayList<>();
        for (int at = 0; at < last.size(); at++) {
            final JsonObject head = new JsonObject();
            head.addProperty(FORM, FORMAT);
            head.addProperty(SEAL, Links.seal().of("chat", id, Integer.toString(at), last.get(at)));
            out.add(head + "\n" + last.get(at));
        }
        return out;
    }

    /* One writing of a chat at a time, each on top of the last, so that no answer is about a file changed since. */
    private void save(final Saving what) {
        final String id = what.chat().id();
        if (later) {
            onRefused.run();
            return;
        }
        if (saving.containsKey(id)) {
            saving.put(id, Optional.of(what));
            return;
        }
        final List<String> parts = parts(id, what.messages());
        final Map<String, String> fresh = new LinkedHashMap<>();
        for (int at = 0; at < parts.size(); at++) {
            if (!parts.get(at).equals(written.get(path(id, at)))) {
                fresh.put(path(id, at), parts.get(at));
            }
        }
        final String goal = what.goal().isEmpty() ? "" : goalFile(id, what.goal());
        if (goal.isEmpty()) {
            forgetGoal(id);
        } else if (!goal.equals(written.get(goalPath(id)))) {
            fresh.put(goalPath(id), goal);
        }
        final Chat chat = what.chat();
        chats.replaceAll(each -> each.id().equals(id) ? chat.under(id, parts.size()) : each);
        saving.put(id, Optional.empty());
        write(what, new ArrayList<>(fresh.entrySet()));
    }

    private void write(final Saving what, final List<Map.Entry<String, String>> left) {
        final String id = what.chat().id();
        if (left.isEmpty()) {
            keepIndex();
            saving.remove(id).ifPresent(this::save);
            return;
        }
        final Map.Entry<String, String> one = left.removeFirst();
        link.work(DoWork.Kind.WRITE, one.getKey(), one.getValue(), written.get(one.getKey()), done -> {
            if (done.ok()) {
                written.put(one.getKey(), one.getValue());
                write(what, left);
                return;
            }
            final Saving last = saving.remove(id).orElse(what);
            if (done.text().equals(DoWork.CHANGED)) {
                apart(last);
            } else {
                refused(last, done);
            }
        });
    }

    /* Another window or another player went on with the same chat: this one goes on under a name of its own. */
    private void apart(final Saving what) {
        final Chat was = what.chat();
        final String id = UUID.randomUUID().toString();
        written.keySet().removeIf(each -> each.startsWith(folder() + "/chats/" + was.id()));
        chats.removeIf(each -> each.id().equals(was.id()));
        touched.remove(was.id());
        final Chat chat = was.under(id, 1);
        put(chat);
        what.moved().accept(id);
        save(new Saving(chat, what.messages(), what.goal(), what.moved()));
    }

    /* Tried again as long as the shelf is open: with the disk full, or with the computer's screen closed for a while. */
    private void refused(final Saving what, final WorkDone done) {
        owing.put(what.chat().id(), what);
        triedAt = Links.now();
        if (!ComputerLink.unanswered(done)) {
            onRefused.run();
        }
    }

    /*
     * Writes the list of what there is. Another window of the agent, or another player at the same computer, may have
     * written it since: it is read again first, what they added is taken in and what they deleted is let go, and it is
     * written only if it still is as it was read.
     */
    private void keepIndex() {
        if (!read || writing) {
            owed = true;
            return;
        }
        owed = false;
        writing = true;
        link.work(DoWork.Kind.READ, index(), "", null, had -> {
            if (ComputerLink.unanswered(had)) {
                writing = false;
                owed = true;
                return;
            }
            if (had.ok() && !take(had.text()) && !had.text().isBlank()) {
                // Somebody left a slip in it: it is set aside before it is written over.
                link.work(DoWork.Kind.KEEP, folder() + "/index.bad.json", had.text(), null, done -> { });
            }
            if (later) {
                writing = false;
                return;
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
        final JsonObject out = file.deepCopy();
        out.addProperty(FORM, FORMAT);
        if (pick != null) {
            final JsonObject picks = out.get(PICKS) instanceof JsonObject there ? there : new JsonObject();
            final JsonObject mine = new JsonObject();
            mine.addProperty("model", pick.model());
            mine.addProperty("effort", pick.effort());
            picks.add(me(), mine);
            out.add(PICKS, picks);
        }
        final JsonArray all = new JsonArray();
        for (final Chat chat : chats) {
            final JsonObject one = kept(CHATS, "id", chat.id());
            one.addProperty("id", chat.id());
            one.addProperty("title", chat.title());
            one.addProperty("project", chat.project());
            one.addProperty("when", chat.when());
            one.addProperty("parts", chat.parts());
            one.addProperty("by", chat.by());
            one.addProperty("folder", chat.folder());
            one.addProperty("pressed", chat.pressed());
            one.addProperty("halfway", chat.halfway());
            all.add(one);
        }
        out.add(CHATS, all);
        final JsonArray folders = new JsonArray();
        for (final Project project : projects) {
            final JsonObject one = kept(PROJECTS, "name", project.name());
            one.addProperty("name", project.name());
            one.addProperty("folder", project.folder());
            one.addProperty("instructions", project.instructions());
            if (project.own()) {
                // Another player's keeps the seal of theirs, by which their own game knows it.
                one.addProperty(SEAL, seal(project.name(), project.folder(), project.instructions()));
            }
            folders.add(one);
        }
        out.add(PROJECTS, folders);
        return out.toString();
    }

    /* An entry of the list as it was read, with whatever this version knows nothing of; a new one for none. */
    private JsonObject kept(final String list, final String key, final String is) {
        if (file.get(list) instanceof JsonArray all) {
            for (final JsonElement each : all) {
                if (each instanceof JsonObject one && said(one, key).equals(is)) {
                    return one.deepCopy();
                }
            }
        }
        return new JsonObject();
    }

    /*
     * Takes in what the file says. Whoever sits at the computer may have written in it, so what does not read of it is
     * passed over, one entry at a time; of a chat or a project it stands, unless this shelf changed it or let it go
     * since. Whether it read at all.
     */
    private boolean take(final String text) {
        final Optional<JsonObject> found = Nesting.object(text);
        if (found.isEmpty()) {
            return false;
        }
        file = found.get();
        later = number(file, FORM) > FORMAT;
        if (pick == null && file.get(PICKS) instanceof JsonObject picks && picks.get(me()) instanceof JsonObject mine) {
            pick = new Pick(said(mine, "model"), said(mine, "effort"));
        }
        final Map<String, Chat> talks = new LinkedHashMap<>();
        entries(CHATS).forEach(one -> chat(one).ifPresent(chat -> talks.put(chat.id(), chat)));
        final Map<String, Project> named = new LinkedHashMap<>();
        entries(PROJECTS).forEach(one -> {
            final Project project = project(one);
            if (!project.name().isEmpty() && named.size() < MOST_PROJECTS) {
                named.put(project.name(), project);
            }
        });
        chats.removeIf(each -> !touched.contains(each.id()));
        talks.values().stream().filter(each -> !gone.contains(each.id()) && !touched.contains(each.id()))
                .forEach(chats::add);
        chats.sort(Comparator.comparingLong(Chat::when).reversed());
        projects.removeIf(each -> !touched.contains(each.name()));
        named.values().stream().filter(each -> !gone.contains(each.name()) && !touched.contains(each.name()))
                .forEach(this::put);
        return true;
    }

    private List<JsonObject> entries(final String list) {
        final List<JsonObject> out = new ArrayList<>();
        if (file.get(list) instanceof JsonArray all) {
            all.forEach(each -> {
                if (each instanceof JsonObject one) {
                    out.add(one);
                }
            });
        }
        return out;
    }

    private static Optional<Chat> chat(final JsonObject in) {
        final String id = said(in, "id");
        return !ID.matcher(id).matches() ? Optional.empty() : Optional.of(new Chat(id,
                Plain.visible(said(in, "title")).replace('\n', ' '), said(in, "project"), number(in, "when"),
                (int) Math.clamp(number(in, "parts"), 1L, MOST_PARTS), said(in, "by"),
                Plain.visible(said(in, "folder")).replace('\n', ' '),
                (int) Math.clamp(number(in, "pressed"), 0L, MOST_PRESSED), said(in, "halfway").equals("true")));
    }

    private static Project project(final JsonObject in) {
        final String name = said(in, "name");
        final String folder = said(in, "folder");
        final String instructions = said(in, "instructions");
        final boolean own = Links.seal().is(said(in, SEAL), "project", name, folder, instructions);
        if (own) {
            return new Project(name, folder, instructions, true);
        }
        final String plain = Plain.visible(instructions);
        return new Project(Plain.name(name, MOST_NAME), Plain.isVisible(folder) ? Paths.tidy(folder) : "",
                plain.substring(0, Math.min(plain.length(), MOST_INSTRUCTIONS)), false);
    }

    private static String seal(final String name, final String folder, final String instructions) {
        return Links.seal().of("project", name, folder, instructions);
    }

    private static String me() {
        return Minecraft.getInstance().getUser().getProfileId().toString();
    }

    private static String said(final JsonObject in, final String key) {
        return in.get(key) instanceof JsonPrimitive found ? found.getAsString() : "";
    }

    private static long number(final JsonObject in, final String key) {
        try {
            return in.get(key) instanceof JsonPrimitive found ? found.getAsLong() : 0L;
        } catch (final NumberFormatException noNumber) {
            return 0L;
        }
    }
}
