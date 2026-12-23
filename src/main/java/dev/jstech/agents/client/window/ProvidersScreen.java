/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.book.ProviderBook;
import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.link.ComputerLink;
import dev.jstech.agents.client.link.Links;
import dev.jstech.agents.model.AgentModel;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.Standing;
import dev.jstech.agents.provider.Endpoint;
import dev.jstech.agents.provider.Provider;
import dev.jstech.agents.provider.WireFormat;
import dev.jstech.core.text.TextKey;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Which real provider stands behind each of the agents' models, for this player: kept in a file of this machine and
 * told to nobody. It stands over whatever is open, a computer's screen among it.
 */
public final class ProvidersScreen extends Screen {

    private final Pen pen = new Pen();
    @Nullable
    private final ComputerLink link;
    private final InputBox url = new InputBox(300, false);
    private final InputBox key = new InputBox(400, false).masked();
    private final InputBox real = new InputBox(120, false);
    private final InputBox painter = new InputBox(120, false);
    private WireFormat format = WireFormat.ANTHROPIC;
    private AgentModel model;
    private boolean server;
    @Nullable
    private InputBox writing;
    private String result = "";
    private int resultInk;
    @Nullable
    private Screen parent;

    private static final int WIDE = 462;
    private static final int TALL = 238;
    private static final int BAR = 17;
    private static final int RAIL = 74;
    private static final int MODELS = 122;
    private static final int LABEL = 62;
    private static final double SECOND = 1_000.0;

    private ProvidersScreen(final AgentModel model, @Nullable final ComputerLink link) {
        super(Component.literal(AgentTexts.say(ScreenTexts.TITLE)));
        this.model = model;
        this.link = link;
        show(model);
    }

    /**
     * Opens it at that model, over whatever is open. A player who has not read yet what leaves the game reads that
     * first.
     *
     * @param link the computer an agent is open on, whose server is told of; null for none
     */
    public static void open(final AgentModel model, @Nullable final ComputerLink link) {
        final Minecraft game = Minecraft.getInstance();
        if (!Links.book().accepted()) {
            FirstRunScreen.open(model.brand(), link);
        } else if (!(game.screen instanceof ProvidersScreen)) {
            game.pushGuiLayer(new ProvidersScreen(model, link));
        }
    }

    /** The same as a screen of its own, for the list of mods, which it goes back to. */
    public static Screen alone(final Screen parent) {
        final ProvidersScreen out = new ProvidersScreen(AgentModels.ALL.getFirst(), null);
        out.parent = parent;
        return out;
    }

    /** Where words holding that stand now, so that a test clicks what a player sees, or empty when none do. */
    public Optional<int[]> find(final String words) {
        return pen.find(words);
    }

    @Override
    public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY,
                                 final float partialTick) {
        graphics.fill(0, 0, width, height, ScreenLook.PALETTE.get().shade());
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        final ScreenLook.Colours c = ScreenLook.PALETTE.get();
        pen.begin(graphics, font, mouseX, mouseY);
        final int w = Math.min(WIDE, width - 8);
        final int h = Math.min(TALL, height - 6);
        final int x = (width - w) / 2;
        final int y = (height - h) / 2;
        pen.box(x, y, w, h, c.screen(), c.line());
        pen.fill(x + 1, y + 1, w - 2, BAR, c.rail());
        pen.words("J's Agents", x + 8, y + 6, c.accent());
        pen.words(AgentTexts.say(ScreenTexts.TITLE), x + 14 + pen.width("J's Agents"), y + 6, c.dim());
        rail(c, x + 1, y + 1 + BAR, h - 2 - BAR);
        final int left = x + RAIL + 10;
        if (server) {
            server(c, left, y + BAR + 8, x + w - 10 - left, y + h);
        } else {
            models(c, left, y + BAR + 8);
            form(c, left + MODELS + 12, y + BAR + 8, x + w - 10);
        }
        final String done = AgentTexts.say(ScreenTexts.DONE);
        ScreenButtons.draw(pen, c, x + w - 10 - pen.width(done) - 16, y + h - 20, done, true, this::onClose);
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        writing = null;
        return pen.click(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(final int pressed, final int scanCode, final int modifiers) {
        if (writing != null && pressed == GLFW.GLFW_KEY_TAB) {
            final List<InputBox> all = painted() ? List.of(url, key, real, painter) : List.of(url, key, real);
            writing = all.get((all.indexOf(writing) + 1) % all.size());
            return true;
        }
        if (writing != null && writing.key(pressed, modifiers)) {
            keep();
            return true;
        }
        return super.keyPressed(pressed, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(final char typed, final int modifiers) {
        if (writing == null) {
            return false;
        }
        writing.typed(typed);
        keep();
        return true;
    }

    @Override
    public void onClose() {
        // Who sets a provider up here has read what leaves the game: the address and the key are where it goes.
        Links.book().save();
        if (parent == null) {
            super.onClose();
        } else {
            Minecraft.getInstance().setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** What the last test came to, for a test of this screen. */
    public String result() {
        return result;
    }

    /** Sets a provider for that model as the player would write it, for a test of this screen. */
    public void write(final AgentModel of, final Provider provider) {
        show(of);
        format = provider.format();
        url.editor().set(provider.url());
        key.editor().set(provider.key());
        real.editor().set(provider.model());
        painter.editor().set(provider.pictureModel());
        keep();
    }

    /** Asks the provider written something small, as the Test button does. */
    public void test() {
        final ScreenLook.Colours c = ScreenLook.PALETTE.get();
        final Provider provider = written();
        final Optional<Endpoint.Problem> problem = Endpoint.problem(provider.url());
        if (!provider.ready()) {
            say(problem.isPresent() && !provider.url().isEmpty() ? ScreenTexts.of(problem.get())
                    : ScreenTexts.missing(), c.bad());
            return;
        }
        say(ScreenTexts.TESTING, c.dim());
        final long begun = System.nanoTime();
        ProviderTest.run(provider, () -> {
            final double took = (System.nanoTime() - begun) / 1_000_000.0 / SECOND;
            result = AgentTexts.say(ScreenTexts.ANSWERED, String.format(Locale.ROOT, "%.1f", took));
            resultInk = c.good();
        }, failure -> say(ScreenTexts.of(failure.kind()), c.bad()));
    }

    private void say(final TextKey what, final int ink) {
        result = AgentTexts.say(what);
        resultInk = ink;
    }

    private void show(final AgentModel fresh) {
        model = fresh;
        server = false;
        writing = null;
        result = "";
        final ProviderBook book = Links.book();
        final Provider provider = book.sharing(model.brand()) ? book.shared(model.brand()) : book.own(model);
        format = provider.format();
        url.editor().set(provider.url());
        key.editor().set(provider.key());
        real.editor().set(provider.model());
        painter.editor().set(provider.pictureModel());
    }

    private Provider written() {
        return new Provider(format, url.text(), key.text(), real.text(), painter.text());
    }

    /* What is written is the provider at once; the file is written as the screen closes. */
    private void keep() {
        result = "";
        if (Links.book().sharing(model.brand())) {
            Links.book().shared(model.brand(), written());
        } else {
            Links.book().own(model, written());
        }
    }

    /* Whether there is a model of pictures to name: only one agent makes them, and only one form has such models. */
    private boolean painted() {
        return model.brand() == Brand.GFT && format == WireFormat.OPENAI;
    }

    private void rail(final ScreenLook.Colours c, final int x, final int y, final int h) {
        pen.fill(x, y, RAIL, h, c.rail());
        int at = y + 5;
        for (final Brand brand : Brand.values()) {
            final boolean on = !server && brand == model.brand();
            tab(c, x, at, on, () -> show(brand.models().getFirst()));
            Marks.onDark(pen.graphics(), brand, x + 7, at + 4);
            pen.words(brand.shown(), x + 21, at + 4, on ? c.accent() : c.words());
            at += 18;
        }
        tab(c, x, at, server, () -> {
            server = true;
            writing = null;
        });
        pen.words(pen.cut(AgentTexts.say(ScreenTexts.SERVER), RAIL - 10), x + 8, at + 4, server ? c.accent()
                : c.words());
    }

    private void tab(final ScreenLook.Colours c, final int x, final int y, final boolean on, final Runnable then) {
        if (on || pen.over(x, y, RAIL, 16)) {
            pen.fill(x, y, RAIL, 16, c.picked());
        }
        if (on) {
            pen.fill(x, y, 2, 16, c.accent());
        }
        pen.spot(x, y, RAIL, 16, then);
    }

    private void models(final ScreenLook.Colours c, final int x, final int y) {
        final Brand brand = model.brand();
        pen.words(pen.cut(AgentTexts.say(ScreenTexts.MODELS_OF, brand.shown().toUpperCase(Locale.ROOT)), MODELS), x, y,
                c.dim());
        int at = y + 12;
        for (final AgentModel each : brand.models()) {
            if (each == model || pen.over(x - 3, at - 3, MODELS, 15)) {
                pen.fill(x - 3, at - 3, MODELS, 15, c.picked());
            }
            if (each == model) {
                pen.fill(x - 3, at - 3, 2, 15, c.accent());
            }
            final boolean mine = Links.book().of(each).ready();
            final boolean theirs = keyed(each);
            final String who = AgentTexts.say(mine ? ScreenTexts.YOURS : theirs ? ScreenTexts.SERVERS_KEY
                    : ScreenTexts.NONE);
            pen.wordsTo(who, x + MODELS - 8, at, mine ? c.good() : theirs ? c.dim() : c.bad());
            pen.words(pen.cut(each.brief(), MODELS - 18 - pen.width(who)), x + 3, at, c.words());
            pen.spot(x - 3, at - 3, MODELS, 15, () -> show(each));
            at += 16;
        }
    }

    private boolean keyed(final AgentModel of) {
        return link != null && link.standing().map(standing -> standing.served().stream()
                .anyMatch(served -> served.keyed() && served.model().equals(of.id()))).orElse(false);
    }

    private void form(final ScreenLook.Colours c, final int x, final int y, final int right) {
        final int w = right - x;
        pen.words(model.shown().toUpperCase(Locale.ROOT), x, y, c.dim());
        int at = y + 14;
        pen.words(AgentTexts.say(ScreenTexts.FORMAT), x, at, c.words());
        int along = x + LABEL;
        for (final WireFormat each : WireFormat.values()) {
            radio(c, along, at - 1, format == each);
            pen.words(each.shown(), along + 12, at, c.words());
            final int wide = 18 + pen.width(each.shown());
            pen.spot(along - 2, at - 3, wide, 13, () -> {
                format = each;
                keep();
            });
            along += wide + 4;
        }
        at = field(c, x, at + 15, w, AgentTexts.say(ScreenTexts.URL), url, "https://");
        at = field(c, x, at, w, AgentTexts.say(ScreenTexts.KEY), key, "");
        at = field(c, x, at, w, AgentTexts.say(ScreenTexts.MODEL), real, AgentTexts.say(ScreenTexts.MODEL_HINT));
        if (painted()) {
            at = field(c, x, at, w, AgentTexts.say(ScreenTexts.PICTURES), painter,
                    AgentTexts.say(ScreenTexts.PICTURES_HINT));
        }
        final boolean same = Links.book().sharing(model.brand());
        pen.box(x + LABEL, at, 9, 9, c.field(), c.dim());
        if (same) {
            pen.fill(x + LABEL + 2, at + 2, 5, 5, c.accent());
        }
        pen.words(pen.cut(AgentTexts.say(ScreenTexts.SAME, model.brand().shown()), w - LABEL - 14), x + LABEL + 14,
                at + 1, c.words());
        pen.spot(x + LABEL - 2, at - 2, w - LABEL, 13, () -> {
            final Provider now = written();
            Links.book().sharing(model.brand(), !same);
            // The one written goes on as the one for all, rather than an empty one in its place.
            if (!same && !Links.book().shared(model.brand()).ready()) {
                Links.book().shared(model.brand(), now);
            }
            show(model);
        });
        at += 14;
        final int wide = ScreenButtons.draw(pen, c, x + LABEL, at, AgentTexts.say(ScreenTexts.TEST), false, this::test);
        pen.words(pen.cut(result, w - LABEL - wide - 8), x + LABEL + wide + 7, at + 3, resultInk);
        at += 20;
        pen.fill(x, at, w, 1, c.line());
        at += 5;
        if (Endpoint.inTheClear(url.text())) {
            at = words(c.warning(), x, at, w, AgentTexts.say(ScreenTexts.IN_THE_CLEAR)) + 3;
        }
        at = words(c.dim(), x, at, w, AgentTexts.say(ScreenTexts.ABOUT, ProviderBook.Side.PLAYER.file())) + 3;
        if (!Links.book().of(model).ready() && !keyed(model) && !painted()) {
            words(c.dim(), x, at, w, AgentTexts.say(ScreenTexts.NOBODY, model.shown(), model.brand().shown()));
        }
    }

    private int field(final ScreenLook.Colours c, final int x, final int y, final int w, final String label,
                      final InputBox box, final String hint) {
        pen.words(pen.cut(label, LABEL - 4), x, y + 3, c.words());
        pen.box(x + LABEL, y, w - LABEL, 14, c.field(), box == writing ? c.accent() : c.line());
        box.draw(pen, x + LABEL + 5, y + 3, w - LABEL - 10, 1, hint, c.words(), c.dim(), box == writing);
        pen.spot(x + LABEL, y, w - LABEL, 14, () -> writing = box);
        return y + 17;
    }

    private void radio(final ScreenLook.Colours c, final int x, final int y, final boolean on) {
        pen.box(x, y, 9, 9, c.field(), c.dim());
        if (on) {
            pen.fill(x + 3, y + 3, 3, 3, c.accent());
        }
    }

    private int words(final int ink, final int x, final int y, final int w, final String text) {
        int at = y;
        for (final String line : pen.wrap(text, w)) {
            pen.words(line, x, at, ink);
            at += Pen.LINE;
        }
        return at;
    }

    /* What this server answers for with keys of its own, as far as the computer an agent is open on tells. */
    private void server(final ScreenLook.Colours c, final int x, final int y, final int w, final int bottom) {
        final Optional<Standing> standing = link == null ? Optional.empty() : link.standing();
        int at = words(c.dim(), x, y, w, AgentTexts.say(ScreenTexts.SERVER_ABOUT, ProviderBook.Side.SERVER.file())) + 6;
        if (standing.isEmpty()) {
            words(c.words(), x, at, w, AgentTexts.say(ScreenTexts.SERVER_UNKNOWN));
            return;
        }
        pen.words(AgentTexts.say(ScreenTexts.SERVER_LEFT, standing.get().questions()), x, at, c.words());
        at += 16;
        for (final Standing.Served served : standing.get().served()) {
            if (at + 12 > bottom - 24) {
                return;
            }
            final String who = AgentTexts.say(served.keyed() ? ScreenTexts.SERVERS_KEY : ScreenTexts.NONE);
            pen.words(pen.cut(AgentModels.of(served.model()).map(AgentModel::shown).orElse(served.model()) + "  "
                    + served.host(), w - pen.width(who) - 12), x, at, c.words());
            pen.wordsTo(who, x + w, at, served.keyed() ? c.good() : c.bad());
            at += 13;
        }
    }
}
