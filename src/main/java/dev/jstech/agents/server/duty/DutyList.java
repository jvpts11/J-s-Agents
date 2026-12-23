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
import dev.jstech.agents.duty.Duty;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.FederatedNetwork;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** The deployed agents as they are listed: to a player's screen, and to another agent. */
final class DutyList {

    private static final int MOST_DOES = 160;
    private static final int MOST_SAID = 600;

    private DutyList() {
    }

    /** The player's own, wherever they are, and everybody's on {@code computer}, as {@code DutyView} reads them. */
    static String of(final DutyDesk desk, final ServerPlayer player, final IComputer computer) {
        final JsonArray out = new JsonArray();
        for (final DutyState each : desk.duties().all()) {
            final boolean here = each.host().equals(computer.address())
                    && each.level().equals(computer.level().dimension());
            if (!here && !each.owner().equals(player.getUUID())) {
                continue;
            }
            final JsonObject one = new JsonObject();
            final Duty duty = each.duty();
            one.addProperty("id", duty.id().toString());
            one.addProperty("name", duty.name());
            one.addProperty("computer", desk.computer(each).map(IComputer::name).orElse(duty.computer()));
            one.addProperty("model", duty.model());
            one.addProperty("effort", duty.effort().id());
            one.addProperty("every", duty.every());
            one.addProperty("letters", duty.letters());
            one.addProperty("owner", each.ownerName());
            one.addProperty("does", cut(duty.instructions(), MOST_SAID));
            one.addProperty("up", desk.computer(each).isPresent());
            one.addProperty("on", each.on());
            one.addProperty("awake", desk.awake(each));
            one.addProperty("last", cut(each.last(), MOST_SAID));
            one.addProperty("trouble", each.trouble());
            one.addProperty("ago", each.woke() < 0L ? -1L : (desk.now() - each.woke()) / DutyDesk.MINUTE);
            out.add(one);
        }
        return out.toString();
    }

    /** The ones an agent on {@code computer} may write to, a line for each; {@code but} is the one that asks. */
    static String told(final DutyDesk desk, final IComputer computer, @Nullable final DutyState but) {
        final StringBuilder out = new StringBuilder("On this computer:\n").append(lines(desk, List.of(computer), but));
        final Optional<INetwork> network = Networks.of(computer);
        network.ifPresent(on -> out.append("On the rest of this network:\n").append(lines(desk, on.computers().stream()
                .filter(each -> !each.address().equals(computer.address())).toList(), but)));
        for (final FederatedNetwork far : network.map(INetwork::federated).orElse(List.of())) {
            out.append("On the federated network '").append(far.name()).append("':\n").append(far.calls()
                    ? lines(desk, far.network().computers(), but)
                    : "(it lets nobody call its computers, so no letter reaches them)\n");
        }
        return out.toString();
    }

    private static String lines(final DutyDesk desk, final List<IComputer> computers, @Nullable final DutyState but) {
        final String all = computers.stream().filter(IComputer::ready).flatMap(each -> desk.duties().on(each).stream())
                .filter(each -> each.on() && each != but).map(each -> "- " + desk.address(each) + " ("
                        + each.duty().runsOn().shown() + (each.duty().letters() ? ", answers letters" : ", takes no"
                        + " letters") + "): " + cut(each.duty().instructions().replace('\n', ' '), MOST_DOES))
                .collect(Collectors.joining("\n"));
        return all.isEmpty() ? "(none at work)\n" : all + "\n";
    }

    private static String cut(final String text, final int most) {
        return text.length() <= most ? text : text.substring(0, most).strip() + "...";
    }
}
