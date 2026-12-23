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
            "Your keys stay in config/%s on this computer and never go to the server. Where you set none, the server's"
                    + " keys serve you, if it has them; where you set one, yours prevails.");
    static final TextKey NOBODY = TextKey.of("jsagents.providers.nobody",
            "%1$s has no provider here and none on the server: %2$s shows it, and says it can't answer with it.");
    static final TextKey IN_THE_CLEAR = TextKey.of("jsagents.providers.in_the_clear",
            "This address is not encrypted: your key could be read on its way.");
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
            "J's Agents sends what you write to Brent, GFT and Orion, and the files and screens of the in-game"
                    + " computers you let them see, to the provider you choose: a real service on the internet, or"
                    + " one on your own machine.");
    static final TextKey FIRST_KEYS = TextKey.of("jsagents.first.keys",
            "Your keys stay in a file on this computer. The server never sees them. It stays off until you set a"
                    + " provider up.");
    static final TextKey FIRST_ASKS = TextKey.of("jsagents.first.asks",
            "Every action an agent takes on an in-game computer asks you first.");
    static final TextKey FIRST_SET_UP = TextKey.of("jsagents.first.set_up", "Set up providers");
    static final TextKey FIRST_NOT_NOW = TextKey.of("jsagents.first.not_now", "Not now");

    private static final TextKey NO_ADDRESS = TextKey.of("jsagents.providers.no_address",
            "That is no address: https://...");
    private static final TextKey MISSING = TextKey.of("jsagents.providers.missing",
            "It needs an address and a model.");
    private static final TextKey KEY_REFUSED = TextKey.of("jsagents.providers.failed.key", "The key was refused");
    private static final TextKey NO_CREDIT = TextKey.of("jsagents.providers.failed.credit", "No credit left");
    private static final TextKey NO_MODEL = TextKey.of("jsagents.providers.failed.model",
            "No such model, or nothing there");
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
