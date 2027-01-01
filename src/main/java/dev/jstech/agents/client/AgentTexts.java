/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.run.Entry;
import dev.jstech.core.text.GameText;
import dev.jstech.core.text.Text;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;
import net.minecraft.network.chat.Component;

/** The sentences the agents' windows and terminals share. */
@TextHolder
public final class AgentTexts {

    public static final TextKey NEW_CHAT = TextKey.of("jsagents.chat.new", "New chat");
    public static final TextKey PROJECTS = TextKey.of("jsagents.chat.projects", "PROJECTS");
    public static final TextKey RECENT = TextKey.of("jsagents.chat.recent", "RECENT");
    public static final TextKey TODAY = TextKey.of("jsagents.chat.today", "Today");
    public static final TextKey EARLIER = TextKey.of("jsagents.chat.earlier", "Earlier");
    public static final TextKey IMAGES = TextKey.of("jsagents.chat.images", "Images");
    public static final TextKey LIBRARY = TextKey.of("jsagents.chat.library", "Library");
    public static final TextKey NO_LIBRARY = TextKey.of("jsagents.chat.no_library",
            "The pictures you save from GFT are kept here.");
    public static final TextKey PROVIDERS = TextKey.of("jsagents.chat.providers", "Providers...");
    public static final TextKey SERVED_BY = TextKey.of("jsagents.chat.served_by", "served by %s");
    private static final TextKey HOST = TextKey.of("jsagents.chat.host", "%s (%s)");
    public static final TextKey SERVED_ON = TextKey.of("jsagents.chat.served_on", "%s on %s");
    public static final TextKey NOT_SERVED = TextKey.of("jsagents.chat.not_served", "no machine serves it");
    public static final TextKey NOT_LOADED = TextKey.of("jsagents.chat.not_loaded", "not loaded");
    public static final TextKey REPLY = TextKey.of("jsagents.chat.reply", "Reply to %s...");
    public static final TextKey MESSAGE = TextKey.of("jsagents.chat.message", "Message %s");
    public static final TextKey ASK = TextKey.of("jsagents.chat.ask", "Ask %s");
    public static final TextKey DESCRIBE = TextKey.of("jsagents.chat.describe", "Describe a picture");
    public static final TextKey HELP = TextKey.of("jsagents.chat.help", "How can %s help?");
    public static final TextKey MORNING = TextKey.of("jsagents.chat.morning", "Good morning, %s");
    public static final TextKey AFTERNOON = TextKey.of("jsagents.chat.afternoon", "Good afternoon, %s");
    public static final TextKey EVENING = TextKey.of("jsagents.chat.evening", "Good evening, %s");
    public static final TextKey CONTEXT = TextKey.of("jsagents.chat.context", "%s of %s");
    public static final TextKey SHARE = TextKey.of("jsagents.chat.share", "Share screen");
    public static final TextKey SHARING = TextKey.of("jsagents.chat.sharing", "Sharing this screen");
    public static final TextKey STOP = TextKey.of("jsagents.chat.stop", "Stop");
    public static final TextKey OPEN = TextKey.of("jsagents.chat.open", "Open");
    /** A file that was not there before, as a label beside its name. */
    public static final TextKey NEW = TextKey.of("jsagents.chat.new_tag", "NEW");
    public static final TextKey LIBRARY_HOLDS = TextKey.of("jsagents.chat.library_holds", "%s in Pictures/GFT");
    public static final TextKey SAVE_PICTURE = TextKey.of("jsagents.chat.save_picture", "Save");
    public static final TextKey WALLPAPER = TextKey.of("jsagents.chat.wallpaper", "Wallpaper");
    public static final TextKey SAVE_PAINT = TextKey.of("jsagents.chat.save_paint", "Paint");
    public static final TextKey SAVED = TextKey.of("jsagents.chat.saved", "Saved to Pictures");
    public static final TextKey HUNG = TextKey.of("jsagents.chat.hung", "It is your wallpaper");
    public static final TextKey NOT_SAVED = TextKey.of("jsagents.chat.not_saved", "The picture could not be saved");
    public static final TextKey PROJECT_FILES = TextKey.of("jsagents.project.files", "Project files");
    public static final TextKey INSTRUCTIONS = TextKey.of("jsagents.project.instructions", "Instructions");
    public static final TextKey NO_INSTRUCTIONS = TextKey.of("jsagents.project.no_instructions",
            "What %s keeps to in this project. Click to write it.");
    public static final TextKey NEW_PROJECT = TextKey.of("jsagents.project.new", "New project");
    public static final TextKey EDIT_PROJECT = TextKey.of("jsagents.project.edit", "Project");
    public static final TextKey NAME = TextKey.of("jsagents.project.name", "Name");
    public static final TextKey FOLDER = TextKey.of("jsagents.project.folder", "Folder of this computer");
    public static final TextKey SAVE = TextKey.of("jsagents.project.save", "Save");
    public static final TextKey CANCEL = TextKey.of("jsagents.project.cancel", "Cancel");
    public static final TextKey REMOVE = TextKey.of("jsagents.project.remove", "Remove");
    public static final TextKey PICK_FILE = TextKey.of("jsagents.chat.pick_file", "Attach a file");
    public static final TextKey UP = TextKey.of("jsagents.chat.up", "..  up");
    public static final TextKey READING_FOLDER = TextKey.of("jsagents.chat.reading_folder", "Looking...");
    public static final TextKey MORE_FILES = TextKey.of("jsagents.chat.more_files", "+%s");
    /* The name of a file let go over the window. */
    public static final TextKey NO_PICTURE = TextKey.of("jsagents.chat.no_picture",
            "%s is no picture that reads here: a PNG, JPEG, BMP or GIF of 16 MB at most does.");
    public static final TextKey SEES_NONE = TextKey.of("jsagents.chat.sees_none",
            "%s's provider sees no pictures. It is told of this one, and can ask Orion what is in it.");
    public static final TextKey NAME_TAKEN = TextKey.of("jsagents.project.name_taken",
            "Another project has that name.");
    public static final TextKey SPENT = TextKey.of("jsagents.chat.spent", "questions: %s, tokens: %s");
    public static final TextKey EMPTY_FOLDER = TextKey.of("jsagents.chat.empty_folder", "Nothing is in here.");

    public static final TextKey READ = TextKey.of("jsagents.did.read", "Read %s");
    public static final TextKey LISTED = TextKey.of("jsagents.did.listed", "Look in %s");
    public static final TextKey SEARCHED = TextKey.of("jsagents.did.searched", "Search for %s");
    public static final TextKey WROTE = TextKey.of("jsagents.did.wrote", "Write %s");
    public static final TextKey EDITED = TextKey.of("jsagents.did.edited", "Edit %s");
    public static final TextKey DELETED = TextKey.of("jsagents.did.deleted", "Delete %s");
    public static final TextKey MADE_FOLDER = TextKey.of("jsagents.did.made_folder", "Make the folder %s");
    public static final TextKey RAN = TextKey.of("jsagents.did.ran", "Run: %s");
    public static final TextKey RAN_APART = TextKey.of("jsagents.did.ran_apart", "Run in the background: %s");
    /* The number the command in the background was given. */
    public static final TextKey LOOKED_AT_RUN = TextKey.of("jsagents.did.looked_at_run", "Look at run %s");
    public static final TextKey WAITED_FOR_RUN = TextKey.of("jsagents.did.waited_for_run", "Wait for run %s");
    public static final TextKey STOPPED_RUN = TextKey.of("jsagents.did.stopped_run", "Stop run %s");
    public static final TextKey LOOKED_AT_WINDOW = TextKey.of("jsagents.did.looked_at_window",
            "Look at the window %s");
    public static final TextKey LOOKED_WHICH = TextKey.of("jsagents.did.looked_which",
            "Look which windows are open");
    public static final TextKey LOOKED = TextKey.of("jsagents.did.looked", "Look at the screen");
    public static final TextKey DREW = TextKey.of("jsagents.did.drew", "Draw %s");
    public static final TextKey LOOKED_UP = TextKey.of("jsagents.did.looked_up", "Look up %s in the manuals");
    public static final TextKey ASKED_WHO = TextKey.of("jsagents.did.asked_who", "Ask who else is at work");
    public static final TextKey WROTE_TO = TextKey.of("jsagents.did.wrote_to", "Write to %s");
    public static final TextKey DEPLOYED = TextKey.of("jsagents.did.deployed", "Leave %s at work");
    public static final TextKey RETIRED = TextKey.of("jsagents.did.retired", "Take %s off its work");
    public static final TextKey REPORTED = TextKey.of("jsagents.did.reported", "Tell you: %s");
    public static final TextKey REVIEW = TextKey.of("jsagents.helper.review", "Second look");
    public static final TextKey REVIEWS = TextKey.of("jsagents.helper.reviews",
            "Looks over what was done, against what you asked");
    public static final TextKey CHECK = TextKey.of("jsagents.helper.check", "Goal");
    public static final TextKey CHECKS = TextKey.of("jsagents.helper.checks", "Looks whether each check holds");
    public static final TextKey NOT_NOW = TextKey.of("jsagents.did.not_now", "not while planning");
    public static final TextKey SLIPPED = TextKey.of("jsagents.did.slipped", "Asked for something it does not have");
    public static final TextKey LINES = TextKey.of("jsagents.did.lines", "%s lines");
    public static final TextKey INSIDE = TextKey.of("jsagents.did.inside", "%s inside");
    public static final TextKey FOUND = TextKey.of("jsagents.did.found", "%s found");
    public static final TextKey NOT_DONE = TextKey.of("jsagents.did.not_done", "not done");
    public static final TextKey DENIED = TextKey.of("jsagents.did.denied", "you said no");

    public static final TextKey WANTS_RUN = TextKey.of("jsagents.wants.run", "%s wants to run:");
    public static final TextKey WANTS_READ = TextKey.of("jsagents.wants.read", "%s wants to read:");
    public static final TextKey WANTS_WRITE = TextKey.of("jsagents.wants.write", "%s wants to change:");
    public static final TextKey WANTS_DELETE = TextKey.of("jsagents.wants.delete", "%s wants to delete:");
    public static final TextKey WANTS_FOLDER = TextKey.of("jsagents.wants.folder", "%s wants to make the folder:");
    public static final TextKey WANTS_WINDOW = TextKey.of("jsagents.wants.window",
            "%s wants to look at a window of your desktop.");
    public static final TextKey WANTS_SCREEN = TextKey.of("jsagents.wants.screen", "%s wants to look at your screen.");
    public static final TextKey WANTS_WRITE_TO = TextKey.of("jsagents.wants.write_to", "%s wants to write to:");
    public static final TextKey WANTS_DEPLOY = TextKey.of("jsagents.wants.deploy", "%s wants to leave at work:");
    public static final TextKey WANTS_RETIRE = TextKey.of("jsagents.wants.retire", "%s wants to take off its work:");
    public static final TextKey ALLOW = TextKey.of("jsagents.wants.allow", "Allow?");
    public static final TextKey YES = TextKey.of("jsagents.wants.yes", "Yes");
    public static final TextKey YES_RUN = TextKey.of("jsagents.wants.yes_run", "Yes, and don't ask again for %s");
    public static final TextKey WANTS_PAINT = TextKey.of("jsagents.wants.paint",
            "%s wants a picture made by your model of pictures, which is paid for:");
    public static final TextKey GOES_TO = TextKey.of("jsagents.wants.goes_to", "What it is told goes to %s.");
    public static final TextKey GOES_TO_SERVER = TextKey.of("jsagents.wants.goes_to_server",
            "What it is told goes through this server, whose owner can read it.");
    public static final TextKey READ_SINCE = TextKey.of("jsagents.wants.read_since", "It has read since: %s");
    public static final TextKey YES_SHORT = TextKey.of("jsagents.wants.yes_short", "Yes, don't ask again");
    public static final TextKey FROM_THE_TOP = TextKey.of("jsagents.wants.from_the_top", "back to the first");
    public static final TextKey MORE_ABOVE = TextKey.of("jsagents.wants.more_above", "%s more lines above: Page Up");
    public static final TextKey YES_READ = TextKey.of("jsagents.wants.yes_read", "Yes, and don't ask again for %s");
    public static final TextKey YES_EDITS = TextKey.of("jsagents.wants.yes_edits",
            "Yes, and don't ask again for edits");
    public static final TextKey YES_SCREEN = TextKey.of("jsagents.wants.yes_screen", "Yes, and don't ask again");
    public static final TextKey YES_WRITE_TO = TextKey.of("jsagents.wants.yes_write_to",
            "Yes, and don't ask again for %s");
    public static final TextKey NO = TextKey.of("jsagents.wants.no", "No");
    public static final TextKey NO_INSTEAD = TextKey.of("jsagents.wants.no_instead",
            "No, and tell %s what to do instead");
    public static final TextKey MORE_BELOW = TextKey.of("jsagents.wants.more_below", "%s more lines below: Page Down");
    public static final TextKey MORE_LINES = TextKey.of("jsagents.wants.more_lines", "%s more lines");

    public static final TextKey THINKING = TextKey.of("jsagents.state.thinking", "%s is thinking...");
    public static final TextKey QUEUED = TextKey.of("jsagents.state.queued",
            "Waiting for a machine with room: %s before you");
    public static final TextKey QUEUED_NEXT = TextKey.of("jsagents.state.queued_next",
            "Waiting for a machine with room: you are next");
    public static final TextKey WORKING = TextKey.of("jsagents.state.working", "%s is working...");

    private static final TextKey STOPPED = TextKey.of("jsagents.note.stopped", "Stopped.");
    private static final TextKey CUT_SHORT = TextKey.of("jsagents.note.cut_short",
            "It stopped here, in the middle of its work. Ask it to go on.");
    private static final TextKey CUT = TextKey.of("jsagents.note.cut",
            "The answer reached the most one takes, and was cut there. Ask it to go on.");
    private static final TextKey DECLINED = TextKey.of("jsagents.note.declined", "%s will not answer this.");
    private static final TextKey SILENT = TextKey.of("jsagents.note.silent", "%s had nothing to say.");
    private static final TextKey TOO_MANY = TextKey.of("jsagents.note.too_many",
            "%s took all the steps one question has. Ask it to go on.");

    private static final TextKey GOING_ROUND = TextKey.of("jsagents.note.going_round",
            "%s was going round in circles: the same thing failed the same way again and again. It was stopped.");
    private static final TextKey GOAL_REACHED = TextKey.of("jsagents.note.goal_reached", "The goal is reached.");
    private static final TextKey GOAL_GIVEN_UP = TextKey.of("jsagents.note.goal_given_up",
            "The goal was given up. What stands in its way is told above.");
    private static final TextKey NOT_KEPT = TextKey.of("jsagents.note.not_kept",
            "This conversation could not be kept: the computer's disk may be full. It is tried again.");
    private static final TextKey NOT_WHOLE = TextKey.of("jsagents.note.not_whole",
            "Part of this conversation could not be read. It goes on as another one, and what is kept stays as it is.");
    private static final TextKey NOT_YOURS = TextKey.of("jsagents.note.not_yours",
            "Somebody else may have changed this conversation, so %s takes it as a text and not as your words.");
    private static final TextKey PROJECT_CHANGED = TextKey.of("jsagents.note.project_changed",
            "Somebody else may have changed this project, so its instructions are left out. Look at it, and save it to"
                    + " have %s keep to it.");
    private static final TextKey WOKE_TOO_OFTEN = TextKey.of("jsagents.note.woke_too_often",
            "It woke as often as this server lets it this hour, and waits.");
    private static final TextKey ANOTHER_PROVIDER = TextKey.of("jsagents.note.another_provider",
            "[J's Agents] %s was left at work on another provider than the one you have now, so nothing is asked for it."
                    + " Leave it at work again to have this one answer.");

    private static final TextKey CANT_REACH = TextKey.of("jsagents.failure.cant_reach",
            "%1$s can't reach %2$s's servers.");
    private static final TextKey OVERLOADED = TextKey.of("jsagents.failure.overloaded", "%2$s is overloaded.");
    private static final TextKey LOST = TextKey.of("jsagents.failure.lost", "%1$s lost its machine.");
    private static final TextKey NOWHERE = TextKey.of("jsagents.failure.nowhere", "%1$s has nowhere to think.");
    private static final TextKey NOT_YET = TextKey.of("jsagents.failure.not_yet", "%1$s is not set up yet.");
    private static final TextKey REFUSED = TextKey.of("jsagents.failure.refused", "%2$s turned %1$s away.");
    private static final TextKey TOO_MUCH = TextKey.of("jsagents.failure.too_much",
            "This is more than %1$s can take in.");
    private static final TextKey NO_MORE = TextKey.of("jsagents.failure.no_more",
            "That was the last question for now.");

    private static final TextKey WHY_NOT_ACCEPTED = TextKey.of("jsagents.failure.why.not_accepted",
            "Nothing leaves the game until you read what does and who gets it, and say yes.");
    private static final TextKey WHY_IN_THE_CLEAR = TextKey.of("jsagents.failure.why.in_the_clear",
            "The address set for %s is not encrypted, so your key was not sent to it: anybody on the way could read it."
                    + " Use one that begins with https.");
    private static final TextKey WHY_HALF_SET = TextKey.of("jsagents.failure.why.half_set",
            "The provider you set for %s lacks a whole address or a model's name.");
    private static final TextKey WHY_NOT_SERVED = TextKey.of("jsagents.failure.why.not_served",
            "No machine of this computer's network has %s loaded. Its file is found in abandoned datacenters, and the"
                    + " Neural Manager loads it.");
    private static final TextKey WHY_MACHINE_SLOW = TextKey.of("jsagents.failure.why.machine_slow",
            "The machine that has %s loaded is too slow to answer with it. Load it on one with faster graphics cards or"
                    + " more memory on them, or choose a smaller model.");
    private static final TextKey WHY_LOST = TextKey.of("jsagents.failure.why.lost",
            "The machine that served %s went off, or let it go. Load it again and ask once more.");
    private static final TextKey WHY_NO_PROVIDER = TextKey.of("jsagents.failure.why.no_provider",
            "No provider answers for %s. Set one up in J's Agents' settings, or ask the server's owner to add a key for"
                    + " the server.");
    private static final TextKey WHY_KEY = TextKey.of("jsagents.failure.why.key",
            "The provider behind %s refused the key.");
    private static final TextKey WHY_CREDIT = TextKey.of("jsagents.failure.why.credit",
            "The account behind %s has no credit left, or reached its limit.");
    private static final TextKey WHY_MODEL = TextKey.of("jsagents.failure.why.model",
            "The provider behind %s knows no model of the name set, or serves nothing at that address.");
    private static final TextKey WHY_LONG = TextKey.of("jsagents.failure.why.long",
            "The conversation is longer than the real model behind %s takes. Begin a new one.");
    private static final TextKey WHY_MANY = TextKey.of("jsagents.failure.why.many",
            "The provider behind %s wants a pause. Try again in a minute.");
    private static final TextKey WHY_OVERLOADED = TextKey.of("jsagents.failure.why.overloaded",
            "The provider behind %s has more to do than it can. Try again in a while.");
    private static final TextKey WHY_BROKEN = TextKey.of("jsagents.failure.why.broken",
            "Something broke on the side of the provider behind %s.");
    private static final TextKey WHY_UNREACHABLE = TextKey.of("jsagents.failure.why.unreachable",
            "Nobody answers at the address set for %s, or the line broke midway.");
    private static final TextKey WHY_SLOW = TextKey.of("jsagents.failure.why.slow",
            "The provider behind %s went silent.");
    private static final TextKey WHY_REFUSED = TextKey.of("jsagents.failure.why.refused",
            "The provider behind %s would not take the request.");
    private static final TextKey WHY_QUESTIONS = TextKey.of("jsagents.failure.why.questions",
            "You asked as much as this server's keys give each player in an hour. A provider of your own for %s has no"
                    + " such limit.");

    private AgentTexts() {
    }

    /** It in the player's language. */
    public static String say(final TextKey key, final Object... with) {
        return GameText.resolve(with.length == 0 ? key.text() : key.with(with));
    }

    /** The machine a model is loaded on, with the network it is on where that is another one than the computer's. */
    public static String host(final Standing.Served served) {
        return served.network().isEmpty() ? served.host() : say(HOST, served.host(), served.network());
    }

    /** What a note says of an answer of that model's. */
    public static String say(final Entry.Noted.Note note, final AgentModel model) {
        final String agent = model.brand().shown();
        return switch (note) {
            case STOPPED -> say(STOPPED);
            case CUT_SHORT -> say(CUT_SHORT);
            case CUT -> say(CUT);
            case DECLINED -> say(DECLINED, agent);
            case SILENT -> say(SILENT, agent);
            case TOO_MANY_STEPS -> say(TOO_MANY, agent);
            case GOING_ROUND -> say(GOING_ROUND, agent);
            case GOAL_REACHED -> say(GOAL_REACHED);
            case GOAL_GIVEN_UP -> say(GOAL_GIVEN_UP);
            case NOT_KEPT -> say(NOT_KEPT);
            case NOT_WHOLE -> say(NOT_WHOLE);
            case NOT_YOURS -> say(NOT_YOURS, agent);
            case PROJECT_CHANGED -> say(PROJECT_CHANGED, agent);
        };
    }

    /** What the player is told of an agent at work whose model somebody else answers for by now. */
    public static Component anotherProvider(final String name) {
        return GameText.component(ANOTHER_PROVIDER.with(name));
    }

    /** What the agent says of having no answer, as its house would. */
    public static String title(final Failure.Kind kind, final AgentModel model) {
        final TextKey key = switch (kind) {
            case OVERLOADED, TOO_MANY -> OVERLOADED;
            case LOST -> LOST;
            case NOT_SERVED, MACHINE_TOO_SLOW -> NOWHERE;
            case NOT_ACCEPTED -> NOT_YET;
            case KEY_REFUSED, NO_CREDIT, REFUSED -> REFUSED;
            case TOO_LONG -> TOO_MUCH;
            case OUT_OF_QUESTIONS -> NO_MORE;
            case STOPPED -> STOPPED;
            case NO_PROVIDER, NO_MODEL, BROKEN, UNREACHABLE, TOO_SLOW, IN_THE_CLEAR, HALF_SET -> CANT_REACH;
        };
        return say(key, model.brand().shown(), model.brand().house());
    }

    /** What is really wrong, and what to do about it. */
    public static String why(final Failure.Kind kind, final AgentModel model) {
        final Text text = switch (kind) {
            case NOT_ACCEPTED -> WHY_NOT_ACCEPTED.text();
            case NOT_SERVED -> WHY_NOT_SERVED.with(model.shown());
            case MACHINE_TOO_SLOW -> WHY_MACHINE_SLOW.with(model.shown());
            case LOST -> WHY_LOST.with(model.shown());
            case NO_PROVIDER -> WHY_NO_PROVIDER.with(model.shown());
            case KEY_REFUSED -> WHY_KEY.with(model.shown());
            case NO_CREDIT -> WHY_CREDIT.with(model.shown());
            case NO_MODEL -> WHY_MODEL.with(model.shown());
            case TOO_LONG -> WHY_LONG.with(model.shown());
            case TOO_MANY -> WHY_MANY.with(model.shown());
            case OVERLOADED -> WHY_OVERLOADED.with(model.shown());
            case BROKEN -> WHY_BROKEN.with(model.shown());
            case UNREACHABLE -> WHY_UNREACHABLE.with(model.shown());
            case TOO_SLOW -> WHY_SLOW.with(model.shown());
            case REFUSED -> WHY_REFUSED.with(model.shown());
            case OUT_OF_QUESTIONS -> WHY_QUESTIONS.with(model.shown());
            case IN_THE_CLEAR -> WHY_IN_THE_CLEAR.with(model.shown());
            case HALF_SET -> WHY_HALF_SET.with(model.shown());
            case STOPPED -> Text.EMPTY;
        };
        return GameText.resolve(text);
    }

    /** Why an agent at work could not answer the last time, by the name its server gives it; empty for none known. */
    public static String trouble(final String name, final AgentModel model) {
        if (name.equals("WOKE_TOO_OFTEN")) {
            return say(WOKE_TOO_OFTEN);
        }
        for (final Failure.Kind each : Failure.Kind.values()) {
            if (each.name().equals(name)) {
                return why(each, model);
            }
        }
        for (final Entry.Noted.Note each : Entry.Noted.Note.values()) {
            if (each.name().equals(name)) {
                return say(each, model);
            }
        }
        return "";
    }

    /** Whether the player does something about it on the providers' screen. */
    public static boolean settled(final Failure.Kind kind) {
        return switch (kind) {
            case NOT_ACCEPTED, NO_PROVIDER, KEY_REFUSED, NO_MODEL, UNREACHABLE, OUT_OF_QUESTIONS, IN_THE_CLEAR,
                 HALF_SET -> true;
            default -> false;
        };
    }
}
