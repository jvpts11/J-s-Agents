/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.terminal;

import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;

/** The sentences of the agents' terminal programs. */
@TextHolder
final class TerminalTexts {

    static final TextKey WELCOME = TextKey.of("jsagents.terminal.welcome", "Welcome back, %s!");
    static final TextKey STARTED = TextKey.of("jsagents.terminal.started", "Getting started");
    static final TextKey RECENT = TextKey.of("jsagents.terminal.recent", "Recent here");
    static final TextKey TIP_PLAN = TextKey.of("jsagents.terminal.tip.plan", "think first, change later");
    static final TextKey TIP_FILE = TextKey.of("jsagents.terminal.tip.file", "hand it a file to read");
    static final TextKey TIP_MODEL = TextKey.of("jsagents.terminal.tip.model", "pick which model answers");
    static final TextKey TIP_SHARE = TextKey.of("jsagents.terminal.tip.share", "shows it this screen, or stops");
    static final TextKey TIP_HELP = TextKey.of("jsagents.terminal.tip.help", "what else can be typed");
    static final TextKey TRY = TextKey.of("jsagents.terminal.try", "Try \"make a page of what we have\"");
    static final TextKey TRY_WORN = TextKey.of("jsagents.terminal.try_worn", "Try \"what was I doing?\"");
    static final TextKey TRIES = TextKey.of("jsagents.terminal.tries", "tries %s");
    static final TextKey SEES = TextKey.of("jsagents.terminal.sees", "What it sees");
    static final TextKey THIS_SCREEN = TextKey.of("jsagents.terminal.this_screen", "this screen");
    static final TextKey INSTEAD_OF = TextKey.of("jsagents.terminal.instead_of",
            "No machine has %1$s loaded now, so %2$s answers. /model picks another.");
    static final TextKey TAGLINE = TextKey.of("jsagents.terminal.tagline", "It sees what you see.");
    static final TextKey ORION_HINT = TextKey.of("jsagents.terminal.orion_hint", "Ask about anything on this screen");
    static final TextKey HELP_KEY = TextKey.of("jsagents.terminal.help_key", "what can be typed");
    static final TextKey CONTEXT = TextKey.of("jsagents.terminal.context", "context");
    static final TextKey LEFT = TextKey.of("jsagents.terminal.left", "%s%% left");
    static final TextKey SHARED = TextKey.of("jsagents.terminal.shared", "screen shared");
    static final TextKey NOT_SHARED = TextKey.of("jsagents.terminal.not_shared", "screen not shared");
    static final TextKey ESC_STOPS = TextKey.of("jsagents.terminal.esc_stops", "stops everything");
    static final TextKey WAITING = TextKey.of("jsagents.terminal.waiting", "waiting for you");
    static final TextKey PLAN = TextKey.of("jsagents.terminal.plan", "Plan");
    static final TextKey STEPS = TextKey.of("jsagents.terminal.steps", "%s steps");
    static final TextKey ACCEPT = TextKey.of("jsagents.terminal.accept", "Accept this plan?");
    static final TextKey ACCEPT_FREE = TextKey.of("jsagents.terminal.accept_free", "Yes, and edit the files");
    static final TextKey ACCEPT_ASKING = TextKey.of("jsagents.terminal.accept_asking", "Yes, and ask before each edit");
    static final TextKey KEEP_PLANNING = TextKey.of("jsagents.terminal.keep_planning", "No, keep planning");
    static final TextKey HELPERS = TextKey.of("jsagents.terminal.helpers", "Helpers (%s)");
    static final TextKey DONE = TextKey.of("jsagents.terminal.done", "done");
    static final TextKey RUNNING = TextKey.of("jsagents.terminal.running", "running");
    static final TextKey FAILED = TextKey.of("jsagents.terminal.failed", "failed");
    static final TextKey INSTEAD = TextKey.of("jsagents.terminal.instead", "What to do instead:");
    static final TextKey PICK_MODEL = TextKey.of("jsagents.terminal.pick_model", "Which model answers?");
    static final TextKey PICK_EFFORT = TextKey.of("jsagents.terminal.pick_effort", "How hard does it try?");
    static final TextKey NO_HARDER = TextKey.of("jsagents.terminal.no_harder",
            "%s tries no harder than %s. A larger model does.");
    static final TextKey PICK_CHAT = TextKey.of("jsagents.terminal.pick_chat", "Which conversation do you go on with?");
    static final TextKey NO_CHATS = TextKey.of("jsagents.terminal.no_chats", "No conversation is kept here yet.");
    /* Beside the model, the mode or the effort of a list that is the one now. */
    static final TextKey IN_USE = TextKey.of("jsagents.terminal.in_use", "(now)");
    static final TextKey NO_CHATS_HERE = TextKey.of("jsagents.terminal.no_chats_here",
            "No conversation of this folder is kept. /resume lists those of the others.");
    /* The day it was last gone on with. */
    static final TextKey HALF_DONE = TextKey.of("jsagents.terminal.half_done", "half done, %s");
    static final TextKey TIP_HALF_DONE = TextKey.of("jsagents.terminal.tip_half_done",
            "goes on with what was left half done");
    static final TextKey UNKNOWN = TextKey.of("jsagents.terminal.unknown",
            "There is no %s. /help lists what there is.");
    static final TextKey HELP = TextKey.of("jsagents.terminal.help",
            "/model  which model answers\n/effort  how hard it tries\n/mode  how much it does before it asks\n"
                    + "/plan  only reads, and shows what it would do\n/auto  goes on by itself until it is done\n"
                    + "/goal  what is to be so, worked at until it is\n/compact  presses the conversation into its"
                    + " memory\n/clear  a new conversation, and a clear head\n/resume  one kept on this computer\n"
                    + "/agents  the ones left at work\n/providers  who answers for the models\n"
                    + "/exit  back to the prompt\n@file  adds a file to what you ask, a picture too\n"
                    + "ctrl+v  pastes a picture copied here, as print screen copies one\n"
                    + "ctrl+o  shows what is folded, or folds it again");
    static final TextKey PICK_MODE = TextKey.of("jsagents.terminal.pick_mode", "How much does it do before it asks?");
    static final TextKey HELP_SHARE = TextKey.of("jsagents.terminal.help_share",
            "/share  shows it the screen, or stops");
    static final TextKey NO_FILE = TextKey.of("jsagents.terminal.no_file", "There is no file %s here.");

    static final TextKey LEFT_OUT = TextKey.of("jsagents.terminal.left_out",
            "%s letters of what you pasted did not fit. @file hands over a whole file.");
    static final TextKey MADE = TextKey.of("jsagents.terminal.made", "Made %s (a Paint file, %s x %s).");
    static final TextKey AGAIN_TO_LEAVE = TextKey.of("jsagents.terminal.again_to_leave", "Ctrl+C once more leaves.");

    static final TextKey TOME_USAGE = TextKey.of("jsagents.tome.usage",
            "Say what you want done: tome \"say how long an order will take\". help tome tells what may stand before"
                    + " it.");
    static final TextKey TOME_AGREE = TextKey.of("jsagents.tome.agree", "You did not type this here. Enter asks it, "
            + "Escape leaves.");
    static final TextKey TOME_READ = TextKey.of("jsagents.tome.read", "read %s");
    static final TextKey TOME_READING = TextKey.of("jsagents.tome.reading", "reading %s");
    static final TextKey TOME_LISTED = TextKey.of("jsagents.tome.listed", "looked in %s");
    static final TextKey TOME_LISTING = TextKey.of("jsagents.tome.listing", "looking in %s");
    static final TextKey TOME_SEARCHED = TextKey.of("jsagents.tome.searched", "searched for %s");
    static final TextKey TOME_SEARCHING = TextKey.of("jsagents.tome.searching", "searching for %s");
    static final TextKey TOME_LOOKED_UP = TextKey.of("jsagents.tome.looked_up", "looked up %s");
    static final TextKey TOME_LOOKING_UP = TextKey.of("jsagents.tome.looking_up", "looking up %s");
    static final TextKey TOME_WROTE = TextKey.of("jsagents.tome.wrote", "wrote %s");
    static final TextKey TOME_WRITING = TextKey.of("jsagents.tome.writing", "writing %s");
    static final TextKey TOME_CHANGED = TextKey.of("jsagents.tome.changed", "changed %s");
    static final TextKey TOME_CHANGING = TextKey.of("jsagents.tome.changing", "changing %s");
    static final TextKey TOME_DELETED = TextKey.of("jsagents.tome.deleted", "deleted %s");
    static final TextKey TOME_DELETING = TextKey.of("jsagents.tome.deleting", "deleting %s");
    static final TextKey TOME_RAN = TextKey.of("jsagents.tome.ran", "ran %s");
    static final TextKey TOME_RUNNING = TextKey.of("jsagents.tome.running", "running %s");
    static final TextKey TOME_TYPING = TextKey.of("jsagents.tome.typing", "typing %s");
    static final TextKey TOME_TOKENS = TextKey.of("jsagents.tome.tokens", "%s tokens");
    static final TextKey TOME_TOOK = TextKey.of("jsagents.tome.took", "in %s, %s tokens");
    static final TextKey TOME_FILES = TextKey.of("jsagents.tome.files", "%s files");
    static final TextKey TOME_APPLY = TextKey.of("jsagents.tome.apply", "Apply this change?");
    static final TextKey TOME_RUN = TextKey.of("jsagents.tome.run", "Run this?");
    static final TextKey TOME_ALLOW = TextKey.of("jsagents.tome.allow", "Allow this?");
    static final TextKey TOME_DELETE = TextKey.of("jsagents.tome.delete", "Delete %s?");
    static final TextKey TOME_YES = TextKey.of("jsagents.tome.yes", "yes");
    static final TextKey TOME_NO = TextKey.of("jsagents.tome.no", "no");
    static final TextKey TOME_FILE = TextKey.of("jsagents.tome.file", "1 file");

    private TerminalTexts() {
    }
}
