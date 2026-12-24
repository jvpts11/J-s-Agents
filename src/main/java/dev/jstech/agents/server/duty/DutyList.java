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
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.text.Plain;
import dev.jstech.computers.api.machine.IComputer;
import dev.jstech.computers.api.network.FederatedNetwork;
import dev.jstech.computers.api.network.INetwork;
import dev.jstech.computers.api.network.Networks;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** The deployed agents as they are listed: to a player's screen, and to another agent. */
final class DutyList {

    private static final int MOST_DOES = 160;
    private static final int MOST_SAID = 240;
    private static final int MOST_NAME = 48;

    private DutyList() {
    }

    /**
     * The player's own, wherever they are, and everybody's on {@code computer}, as the player's window reads them.
     * Somebody else's goes by a name for this list alone: its own id is what its player's game answers for.
     */
    static String of(final DutyDesk desk, final ServerPlayer player, final IComputer computer) {
        final List<DutyState> there = desk.duties().on(computer);
        final JsonArray out = new JsonArray();
        int letters = 2;
        for (final DutyState each : desk.duties().all().stream().filter(one -> there.contains(one)
                || one.owner().equals(player.getUUID())).sorted(Comparator.comparing(one ->
                !one.owner().equals(player.getUUID()))).toList()) {
            final JsonObject one = one(desk, player, each, there.contains(each));
            // One whole entry too few is a shorter list; half an entry is none at all.
            letters += one.toString().length() + 1;
            if (letters > DoWork.MOST_TEXT) {
                break;
            }
            out.add(one);
        }
        return out.toString();
    }

    private static JsonObject one(final DutyDesk desk, final ServerPlayer player, final DutyState each,
                                  final boolean here) {
        final boolean mine = each.owner().equals(player.getUUID());
        final Optional<IComputer> on = desk.computer(each);
        final Duty duty = each.duty();
        final JsonObject one = new JsonObject();
        one.addProperty("id", mine ? duty.id().toString() : handle(each));
        one.addProperty("name", duty.name());
        one.addProperty("computer", on.map(IComputer::name).orElse(duty.computer()));
        one.addProperty("host", duty.computer());
        one.addProperty("model", duty.model());
        one.addProperty("effort", duty.effort().id());
        one.addProperty("every", duty.every());
        one.addProperty("hears", duty.hears().id());
        one.addProperty("owner", each.ownerName());
        one.addProperty("mine", mine);
        one.addProperty("here", here);
        one.addProperty("does", mine || here ? cut(duty.instructions(), MOST_SAID) : "");
        one.addProperty("up", on.isPresent());
        one.addProperty("on", each.on());
        one.addProperty("held", each.rest() == DutyState.Rest.HELD);
        one.addProperty("awake", desk.awake(each));
        one.addProperty("last", mine || here ? cut(each.last(), MOST_SAID) : "");
        one.addProperty("trouble", each.trouble());
        one.addProperty("ago", each.woke() < 0L ? -1L : Math.max(0L, desk.now() - each.woke()) / DutyDesk.MINUTE);
        one.addProperty("questions", each.questions());
        one.addProperty("tokens", each.tokens());
        return one;
    }

    /** What somebody else's agent goes by in a list, which says nothing of its id. */
    static String handle(final DutyState of) {
        return UUID.nameUUIDFromBytes(("jsagents:list/" + of.duty().id()).getBytes(StandardCharsets.UTF_8)).toString();
    }

    /**
     * The ones an agent of {@code asker} on {@code computer} may write to, a line for each. What another player's does
     * is that player's own word, written for nobody here: only its address, its model and whether it answers are told.
     *
     * @param but the one that asks, left out of its own list
     */
    static String told(final DutyDesk desk, final IComputer computer, final UUID asker,
                       @Nullable final DutyState but) {
        final StringBuilder out = new StringBuilder("On this computer:\n")
                .append(lines(desk, List.of(computer), asker, but));
        final Optional<INetwork> network = Networks.of(computer);
        network.ifPresent(on -> out.append("On the rest of this network:\n").append(lines(desk, on.computers().stream()
                .filter(each -> !each.node().equals(computer.node())).toList(), asker, but)));
        for (final FederatedNetwork far : network.map(INetwork::federated).orElse(List.of())) {
            out.append("On the federated network '").append(Plain.name(far.name(), MOST_NAME)).append("':\n")
                    .append(far.calls() ? lines(desk, far.network().computers(), asker, but)
                            : "(it lets nobody call its computers, so no letter reaches them)\n");
        }
        return out.toString();
    }

    private static String lines(final DutyDesk desk, final List<IComputer> computers, final UUID asker,
                                @Nullable final DutyState but) {
        final String all = computers.stream().filter(IComputer::ready).flatMap(each -> desk.duties().on(each).stream())
                .filter(each -> each.on() && each != but).map(each -> line(desk, each, each.owner().equals(asker)))
                .collect(Collectors.joining("\n"));
        return all.isEmpty() ? "(none at work)\n" : all + "\n";
    }

    private static String line(final DutyDesk desk, final DutyState each, final boolean mine) {
        final Duty duty = each.duty();
        final String answers = switch (duty.hears()) {
            case NOBODY -> "takes no letters";
            case MINE -> mine ? "answers letters" : "answers its own player's agents alone";
            case NETWORK -> "answers letters of its network";
            case ANYBODY -> "answers letters";
        };
        return "- " + desk.address(each) + " (" + duty.runsOn().shown() + ", " + answers + (mine ? "): "
                + cut(duty.instructions().replace('\n', ' '), MOST_DOES) : ", another player's)");
    }

    private static String cut(final String text, final int most) {
        return text.length() <= most ? text : text.substring(0, most).strip() + "...";
    }
}
