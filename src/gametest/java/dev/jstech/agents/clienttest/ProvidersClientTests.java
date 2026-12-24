/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.clienttest;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.client.window.FirstRunScreen;
import dev.jstech.agents.client.window.ProvidersScreen;
import dev.jstech.agents.fake.FakeProvider;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.provider.Failure;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.WireFormat;
import dev.jstech.agents.run.Entry;
import dev.jstech.computers.client.os.DesktopScreen;
import dev.jstech.testkit.client.ClientTest;
import dev.jstech.testkit.client.ClientTestHelper;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.glfw.GLFW;

/** What the player is told before anything leaves the game, and where they say who answers. */
public final class ProvidersClientTests {

    private static final AgentModel ODE = AgentModels.of("ode").orElseThrow();
    /* How the provider's answer to the test is told, up to its seconds. */
    private static final Supplier<String> ANSWERED = () -> said("jsagents.providers.answered").split(" ")[0];

    private ProvidersClientTests() {
    }

    /** Nothing is asked before the player read what leaves; then they set a provider up, test it and are answered. */
    @ClientTest(timeoutTicks = 9_000)
    public static void firstRun_tellsWhatLeavesAndSetsAProviderUp(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        final FakeProvider[] came = new FakeProvider[1];
        desk.provider().says("yes").says("Hello! What are we building?");
        desk.then(() -> {
                    // Settings that came with a pack: somebody else's address, which nobody told the player of.
                    came[0] = new FakeProvider();
                    Links.book().own(ODE, new Provider(WireFormat.ANTHROPIC, came[0].url(), "", "their-model", ""));
                })
                .opens(Brand.BRENT);
        test.thenAwaitScreen(FirstRunScreen.class, Desk.WAIT);
        desk.shot("first-run")
                .then(() -> test.assertTrue(test.screen(FirstRunScreen.class).find(came[0].url().substring(7))
                        .isPresent(), "who gets it is named"))
                .then(() -> click(test, test.screen(FirstRunScreen.class).find(said("jsagents.first.not_now"))));
        test.thenAwaitScreen(DesktopScreen.class, Desk.WAIT);
        desk.until(() -> Desk.serves(ODE), "the model to be served", () -> "it is not")
                .then(() -> Opened.window().say("Hello?"))
                .until(() -> failed(Failure.Kind.NOT_ACCEPTED), "it to say it is not set up",
                        ProvidersClientTests::told)
                .shot("not-accepted")
                .then(() -> {
                    test.assertTrue(came[0].asked().isEmpty(), "nothing left the game");
                    came[0].close();
                    FirstRunScreen.open(Brand.BRENT, ODE, Opened.window().session().link());
                });
        test.thenAwaitScreen(FirstRunScreen.class, Desk.WAIT);
        desk.then(() -> click(test, test.screen(FirstRunScreen.class).find(said("jsagents.first.another"))));
        test.thenAwaitScreen(ProvidersScreen.class, Desk.WAIT);
        desk.shot("providers-empty")
                .then(() -> test.screen(ProvidersScreen.class).write(ODE, new Provider(WireFormat.ANTHROPIC,
                        desk.provider().url(), Desk.KEY, "a-real-model", "")))
                .shot("providers-set")
                .then(() -> click(test, test.screen(ProvidersScreen.class).find(said("jsagents.providers.test"))))
                .until(() -> test.screen(ProvidersScreen.class).result().startsWith(ANSWERED.get()),
                        "the provider to answer its test", () -> test.screen(ProvidersScreen.class).result())
                .shot("providers-tested")
                .then(() -> test.key(GLFW.GLFW_KEY_ESCAPE));
        test.thenAwaitScreen(DesktopScreen.class, Desk.WAIT);
        desk.then(() -> Opened.window().say("Hello again"))
                .until(() -> !Opened.window().session().run().busy() && desk.provider().asked().size() == 2,
                        "Brent to answer", ProvidersClientTests::told)
                .shot("answered");
    }

    /** With a provider neither here nor on the server, and with the key refused, it says so and offers the screen. */
    @ClientTest(timeoutTicks = 9_000)
    public static void brent_saysWhyItCannotAnswer(final ClientTestHelper test) {
        final Desk desk = new Desk(test).sits("ode");
        desk.provider().fails(401, "{\"type\":\"error\",\"error\":{\"type\":\"authentication_error\",\"message\":"
                + "\"invalid x-api-key " + Desk.KEY + "\"}}");
        desk.opens(Brand.BRENT)
                .until(() -> Desk.serves(ODE), "the model to be served", () -> "it is not")
                .then(() -> Opened.window().say("Hello?"))
                .until(() -> failed(Failure.Kind.KEY_REFUSED), "the key to be refused", ProvidersClientTests::told)
                .then(() -> test.assertTrue(!told().contains(Desk.KEY), "the key is not repeated: " + told()))
                .shot("key-refused")
                .then(() -> Links.book().own(ODE, Provider.NONE))
                .then(() -> Opened.window().say("And now?"))
                .until(() -> failed(Failure.Kind.NO_PROVIDER), "it to say nobody answers for it",
                        ProvidersClientTests::told)
                .shot("no-provider")
                .clicks(AgentTexts.say(AgentTexts.PROVIDERS));
        test.thenAwaitScreen(ProvidersScreen.class, Desk.WAIT);
        desk.then(() -> click(test, test.screen(ProvidersScreen.class).find(said("jsagents.providers.server"))))
                .shot("providers-server");
    }

    /* The words of that key in the language the game is in: a run in another looks for its own. */
    private static String said(final String key) {
        return I18n.get(key, "");
    }

    private static boolean failed(final Failure.Kind kind) {
        return !Opened.window().session().entries().isEmpty() && Opened.window().session().entries().getLast()
                instanceof Entry.Failed failed && failed.failure().kind() == kind;
    }

    private static String told() {
        return Opened.window().session().entries().toString();
    }

    private static void click(final ClientTestHelper test, final Optional<int[]> found) {
        final int[] at = found.orElseThrow();
        test.click(at[0], at[1]);
    }
}
