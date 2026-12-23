/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.server.duty;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.jstech.agents.server.AgentsServer;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.web.IProgramSite;
import dev.jstech.computers.api.web.WebAnswer;
import dev.jstech.computers.api.web.WebQuestion;
import java.util.List;
import java.util.Optional;

/**
 * Where the agents of a computer are written to: a site at a port of its own, like any other of the network, so that
 * a player reads with {@code curl} what an agent reads, and shuts it with a rule of the computer's firewall.
 *
 * <p>{@code GET /agents} lists them; {@code POST /letters/<name>} leaves a letter and says under which id, and
 * {@code GET /answers/<id>} gives its answer once there is one.
 */
public final class AgentSite implements IProgramSite {

    private static final int OK = 200;
    private static final int TAKEN = 202;
    private static final int NOT_SO = 409;
    private static final int BAD = 400;
    private static final int GONE = 404;

    @Override
    public Optional<WebAnswer> answer(final IComputer computer, final WebQuestion question) {
        return question.port() != Mail.PORT ? Optional.empty()
                : AgentsServer.now().map(server -> answer(server.duties(), computer, question));
    }

    private static WebAnswer answer(final DutyDesk desk, final IComputer computer, final WebQuestion question) {
        final String path = question.path();
        if (path.startsWith(Mail.LETTERS) && "POST".equals(question.method())) {
            return Letter.read(question.body()).map(letter -> desk.receive(computer,
                    path.substring(Mail.LETTERS.length()), letter).map(why -> error(NOT_SO, why))
                    .orElseGet(() -> said(TAKEN, "id", letter.id().toString())))
                    .orElseGet(() -> error(BAD, "That is no letter."));
        }
        if (path.startsWith(Mail.ANSWERS)) {
            final Optional<LetterBox.Answer> answer = Mail.id(path).flatMap(desk::answer);
            if (answer.isEmpty()) {
                return error(GONE, "There was no such letter.");
            }
            final LetterBox.Answer found = answer.get();
            return found.words() == null ? said(TAKEN, "state", "waiting") : found.ok()
                    ? said(OK, "text", found.words()) : error(NOT_SO, found.words());
        }
        return path.equals("/agents") ? listed(desk, computer) : error(GONE, "There is /agents here, and /letters.");
    }

    private static WebAnswer listed(final DutyDesk desk, final IComputer computer) {
        final JsonArray out = new JsonArray();
        desk.duties().on(computer).stream().filter(DutyState::on).forEach(each -> {
            final JsonObject one = new JsonObject();
            one.addProperty("name", each.duty().name());
            one.addProperty("model", each.duty().runsOn().shown());
            one.addProperty("letters", each.duty().letters());
            out.add(one);
        });
        return WebAnswer.json(out.toString());
    }

    private static WebAnswer said(final int status, final String key, final String what) {
        final JsonObject out = new JsonObject();
        out.addProperty(key, what);
        return new WebAnswer(status, List.of("Content-Type: application/json"), out.toString());
    }

    private static WebAnswer error(final int status, final String why) {
        return said(status, "error", why);
    }
}
