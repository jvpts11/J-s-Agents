/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.gametest;

import dev.jstech.agents.JsAgents;
import dev.jstech.agents.net.AgentsNet;
import dev.jstech.agents.net.AskOwner;
import dev.jstech.agents.net.AskStanding;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.net.OwnerSays;
import dev.jstech.agents.net.RelayOver;
import dev.jstech.agents.net.RelayPart;
import dev.jstech.agents.net.RelayWords;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.net.StopOwner;
import dev.jstech.agents.net.StopWork;
import dev.jstech.agents.net.TakeTurn;
import dev.jstech.agents.net.TalkOver;
import dev.jstech.agents.net.TurnStands;
import dev.jstech.agents.net.TurnsKept;
import dev.jstech.agents.net.WorkDone;
import dev.jstech.agents.net.WorkGoesOn;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.yard.YardSetup;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What goes between a server and its players' games, held to the number the two agree on before they talk. */
@GameTestHolder(JsAgents.MODID)
@PrefixGameTestTemplate(false)
public final class WireGameTests {

    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");
    private static final String OURS = "dev.jstech.agents";
    private static final List<Class<?>> MESSAGES = List.of(AskOwner.class, AskStanding.class, DoWork.class,
            DoWork.Kind.class, Failure.Kind.class, OwnerSays.class, RelayOver.class, RelayPart.class, RelayWords.class,
            Standing.class, Standing.Served.class, StopOwner.class, StopWork.class, TakeTurn.class, TalkOver.class,
            TurnStands.class, TurnsKept.class, TurnsKept.Turn.class, WorkDone.class, WorkGoesOn.class);
    /*
     * The shape each number stands for. When this fails, something that goes over the wire changed: with the last
     * number already released, raise AgentsNet.VERSION and write the new shape beside it; before that, write it over.
     */
    private static final Map<String, String> SHAPES = Map.of("1", "14118e3c");

    private WireGameTests() {
    }

    @GameTest(template = YardSetup.ARENA)
    public static void wire_changesOnlyWithItsNumber(final GameTestHelper helper) {
        final Map<String, String> parts = new LinkedHashMap<>();
        MESSAGES.forEach(each -> shape(each, parts));
        final String whole = parts.toString();
        final String now = Integer.toHexString(whole.hashCode());
        if (!now.equals(SHAPES.get(AgentsNet.VERSION))) {
            LOGGER.error("What goes over the wire is now {}: {}", now, whole);
            helper.fail("number " + AgentsNet.VERSION + " stands for " + SHAPES.get(AgentsNet.VERSION)
                    + " and what goes over is now " + now + "; the log has all of it");
        }
        helper.succeed();
    }

    /* What that is made of, and what each of those parts is made of when it is the mod's own. */
    private static void shape(final Class<?> of, final Map<String, String> parts) {
        if (!of.getName().startsWith(OURS) || parts.containsKey(of.getName())) {
            return;
        }
        if (of.isEnum()) {
            parts.put(of.getName(), Arrays.toString(of.getEnumConstants()));
        } else if (of.isRecord()) {
            final RecordComponent[] all = of.getRecordComponents();
            parts.put(of.getName(), Arrays.stream(all).map(each -> each.getName() + ":" + each.getGenericType()
                    .getTypeName()).toList().toString());
            Arrays.stream(all).forEach(each -> shape(each.getType(), parts));
        }
    }
}
