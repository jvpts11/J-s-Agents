/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.link;

import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.provider.Endpoint;
import dev.jstech.agents.provider.Provider;
import java.util.Optional;

/**
 * Who a player's words go to: the provider of theirs at that address, or this server, which hands them to its own. They
 * are told of each, by name, before the first word goes there.
 *
 * @param id     what it is remembered by
 * @param shown  the address of the player's provider; empty for the server
 * @param server whether it is the server
 */
public record Recipient(String id, String shown, boolean server) {

    /** Who answers for that model there now; empty when nobody does, or the player's own provider is only half set. */
    public static Optional<Recipient> of(final ComputerLink link, final AgentModel model) {
        final Provider mine = Links.book().of(model);
        if (mine.ready()) {
            return Optional.of(of(mine));
        }
        return mine.url().isEmpty() && link.serving(model).filter(Standing.Served::keyed).isPresent()
                ? Optional.of(new Recipient(Links.server(), "", true)) : Optional.empty();
    }

    /** Whether this server may answer for an agent left at work on that model while its player is not there. */
    public static boolean away(final ComputerLink link, final AgentModel model) {
        return new Recipient(Links.server(), "", true).told()
                && link.serving(model).filter(Standing.Served::keyed).isPresent();
    }

    /** That provider of the player's own. */
    public static Recipient of(final Provider provider) {
        final String origin = Endpoint.origin(provider.url());
        return new Recipient(origin, origin.substring(origin.indexOf("//") + 2), false);
    }

    /** Whether the player was told of it and said yes. */
    public boolean told() {
        return Links.keys().told(id);
    }

    /** They were, and did. */
    public void tell() {
        Links.keys().tell(id);
    }
}
