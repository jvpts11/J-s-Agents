/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.provider.Endpoint;
import dev.jstech.agents.provider.Failure;
import dev.jstech.core.text.TextHolder;
import dev.jstech.core.text.TextKey;

/** The sentences of the mod's own screens, on the player's side of the glass. */
@TextHolder
final class ScreenTexts {

    static final TextKey TITLE = TextKey.of("jsagents.providers.title", "providers, on this computer");
    static final TextKey SERVER = TextKey.of("jsagents.providers.server", "This server");
    static final TextKey MODELS_OF = TextKey.of("jsagents.providers.models_of", "%s'S MODELS");
    static final TextKey YOURS = TextKey.of("jsagents.providers.yours", "yours");
    static final TextKey SERVERS_KEY = TextKey.of("jsagents.providers.servers_key", "server's key");
    static final TextKey KEY_HINT = TextKey.of("jsagents.providers.key_hint", "the key for this address");
    static final TextKey KEYS_SPOILED = TextKey.of("jsagents.providers.keys_spoiled",
            "Your file of keys, .jsagents/%s, does not read, so none of them is used.");
    static final TextKey NO_TOOLS = TextKey.of("jsagents.providers.no_tools", "It answers, but takes no tools");
    static final TextKey SILENT = TextKey.of("jsagents.providers.silent", "It answered with nothing");
    static final TextKey NONE = TextKey.of("jsagents.providers.none", "none");
    static final TextKey FORMAT = TextKey.of("jsagents.providers.format", "Format");
    static final TextKey URL = TextKey.of("jsagents.providers.url", "Base URL");
    static final TextKey KEY = TextKey.of("jsagents.providers.key", "Key");
    static final TextKey MODEL = TextKey.of("jsagents.providers.model", "Real model");
    static final TextKey MODEL_HINT = TextKey.of("jsagents.providers.model_hint", "its name at your provider");
    static final TextKey PICTURES = TextKey.of("jsagents.providers.pictures", "For pictures");
    static final TextKey PICTURES_HINT = TextKey.of("jsagents.providers.pictures_hint", "none: it draws them itself");
    static final TextKey SAME = TextKey.of("jsagents.providers.same", "Same provider for all of %s");
    static final TextKey TEST = TextKey.of("jsagents.providers.test", "Test");
    static final TextKey TESTING = TextKey.of("jsagents.providers.testing", "Asking...");
    static final TextKey ANSWERED = TextKey.of("jsagents.providers.answered", "Answered in %s s");
    static final TextKey ABOUT = TextKey.of("jsagents.providers.about",
            "Your keys stay in a folder of your own on this machine, .jsagents, apart from the game's: they are in no"
                    + " modpack you make, and never go to the server. Where you set no provider, the server's serves"
                    + " you, if it has one and you say yes to it; where you set one, yours prevails.");
    static final TextKey NOBODY = TextKey.of("jsagents.providers.nobody",
            "%1$s has no provider here, and this server answers for none of it now: %2$s shows it, and says it can't"
                    + " answer with it.");
    static final TextKey NOBODY_HERE = TextKey.of("jsagents.providers.nobody_here",
            "%s has no provider here. A server you play on may answer for it with its own.");
    static final TextKey IN_THE_CLEAR = TextKey.of("jsagents.providers.in_the_clear",
            "This address is not encrypted, so your key is never sent to it. Use one that begins with https.");
    static final TextKey DONE = TextKey.of("jsagents.providers.done", "Done");
    static final TextKey SERVER_ABOUT = TextKey.of("jsagents.providers.server_about",
            "The owner of a server may set providers of its own for everybody on it, in config/%s. You never see their"
                    + " keys, and they see nothing of yours; what you ask with them goes through the server.");
    static final TextKey SERVER_LEFT = TextKey.of("jsagents.providers.server_left",
            "%s questions left for you this hour");
    static final TextKey SERVER_UNKNOWN = TextKey.of("jsagents.providers.server_unknown",
            "Open an agent on a computer to see which models this server answers for.");

    static final TextKey FIRST_TITLE = TextKey.of("jsagents.first.title", "Before the agents answer");
    static final TextKey FIRST_SENDS = TextKey.of("jsagents.first.sends",
            "J's Agents sends what you write to Brent, GFT and Orion, and to Autopilot where it has no command for it,"
                    + " with the files and screens of the in-game computers they look at, to a provider: a real"
                    + " service on the internet, or one on your own machine. A shared screen shows whatever is on it,"
                    + " your name too.");
    static final TextKey FIRST_TO = TextKey.of("jsagents.first.to", "It would go to %s.");
    static final TextKey FIRST_TO_SERVER = TextKey.of("jsagents.first.to_server",
            "It would go through this server, whose owner can read it, and on to the provider they chose.");
    static final TextKey FIRST_KEYS = TextKey.of("jsagents.first.keys",
            "Your keys stay in a folder of your own on this machine, and the server never sees them. What you say to an"
                    + " agent is kept on the in-game computer, where whoever uses it can read it.");
    static final TextKey FIRST_ASKS = TextKey.of("jsagents.first.asks",
            "An agent reads the folder it is opened in without asking. Any other folder, every command and everything"
                    + " it changes, it asks you about first.");
    static final TextKey FIRST_SET_UP = TextKey.of("jsagents.first.set_up", "Set up providers");
    static final TextKey FIRST_AGREE = TextKey.of("jsagents.first.agree", "Yes, go on");
    static final TextKey FIRST_ANOTHER = TextKey.of("jsagents.first.another", "Another provider");
    static final TextKey FIRST_NOT_NOW = TextKey.of("jsagents.first.not_now", "Not now");

    private static final TextKey NO_ADDRESS = TextKey.of("jsagents.providers.no_address",
            "That is no address: https://...");
    private static final TextKey MISSING = TextKey.of("jsagents.providers.missing",
            "It needs an address and a model.");
    private static final TextKey KEY_REFUSED = TextKey.of("jsagents.providers.failed.key", "The key was refused");
    private static final TextKey NO_CREDIT = TextKey.of("jsagents.providers.failed.credit", "No credit left");
    private static final TextKey NO_MODEL = TextKey.of("jsagents.providers.failed.model",
            "No such model, or nothing there");
    static final TextKey NO_SUCH_MODEL = TextKey.of("jsagents.providers.failed.no_such_model",
            "There is no model called %s there");
    private static final TextKey NOBODY_THERE = TextKey.of("jsagents.providers.failed.nobody", "Nobody answers there");
    private static final TextKey SLOW = TextKey.of("jsagents.providers.failed.slow", "It took too long");
    private static final TextKey BUSY = TextKey.of("jsagents.providers.failed.busy", "It is busy; try again");
    private static final TextKey REFUSED = TextKey.of("jsagents.providers.failed.refused", "It refused the request");

    private ScreenTexts() {
    }

    /** What is wrong with an address, in a few words. */
    static TextKey of(final Endpoint.Problem ignored) {
        return NO_ADDRESS;
    }

    static TextKey missing() {
        return MISSING;
    }

    /** What a test came to when there was no answer, in a few words. */
    static TextKey of(final Failure.Kind kind) {
        return switch (kind) {
            case KEY_REFUSED -> KEY_REFUSED;
            case NO_CREDIT -> NO_CREDIT;
            case NO_MODEL -> NO_MODEL;
            case UNREACHABLE -> NOBODY_THERE;
            case TOO_SLOW -> SLOW;
            case TOO_MANY, OVERLOADED, BROKEN -> BUSY;
            default -> REFUSED;
        };
    }
}
