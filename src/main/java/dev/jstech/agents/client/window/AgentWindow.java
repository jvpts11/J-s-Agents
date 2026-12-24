/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.client.window;

import dev.jstech.agents.client.AgentTexts;
import dev.jstech.agents.client.DutyTexts;
import dev.jstech.agents.client.StartTexts;
import dev.jstech.agents.client.link.AgentSession;
import dev.jstech.agents.client.link.ChatShelf;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.net.DoWork;
import dev.jstech.agents.run.AgentRun;
import dev.jstech.agents.run.Wanted;
import dev.jstech.agents.talk.Tokens;
import dev.jstech.computers.api.client.DesktopProgram;
import dev.jstech.computers.host.IHostAddress;
import dev.jstech.core.api.client.ISkin;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * An agent's window: its chats at the left, the conversation in the middle and, for Brent, a project's files at the
 * right. The three are one window that differs in what each agent is for and in how it looks.
 */
public final class AgentWindow extends DesktopProgram {

    private final AgentSession session;
    private final Brand brand;
    private final Pen pen = new Pen();
    private final PictureShelf pictures;
    private final Conversation conversation;
    private final ProjectPanel projects;
    private final FilePicker picker;
    private final SidePanel side;
    private final Home home;
    private final Composer composer;
    private final Asking asking;
    private final Library library;
    private final DutyPage duties;
    private final ModelMenu models;
    private Page page = Page.CHAT;
    private boolean choosing;
    private boolean told;
    private boolean asked;
    private WindowLayout layout = new WindowLayout(1, 1, false);

    private static final int WIDTH = 458;
    private static final int HEIGHT = 238;
    private static final int LEAST_WIDTH = 230;
    private static final int LEAST_HEIGHT = 170;
    private static final int STRIP = 13;
    private static final int STATUS = 13;
    private static final int METER = 60;
    private static final String PICTURE = "Make a picture: ";

    public AgentWindow(final IHostAddress host, final Brand brand) {
        this.brand = brand;
        this.session = new AgentSession(host, brand, false, "");
        this.pictures = new PictureShelf(session.link());
        this.conversation = new Conversation(session, pictures, this::providers);
        this.projects = new ProjectPanel(session);
        this.picker = new FilePicker(session.link(), this::attach);
        this.side = new SidePanel(this);
        this.home = new Home(this, brand);
        this.composer = new Composer(this);
        this.asking = new Asking(session);
        this.library = new Library(session, pictures);
        this.duties = new DutyPage(this);
        this.models = new ModelMenu(session);
        this.session.heardBy(projects::changed);
    }

    /** Where words holding that stand now, so that a test clicks what a player sees, or empty when none do. */
    public Optional<int[]> find(final String words) {
        return pen.find(words);
    }

    @Override
    public String title() {
        return brand.shown();
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public boolean fillsWindow() {
        return true;
    }

    /** Room for a whole question over the box to write in: nothing is agreed to that is not seen. */
    @Override
    public int leastWidth() {
        return LEAST_WIDTH;
    }

    @Override
    public int leastHeight() {
        return LEAST_HEIGHT;
    }

    @Override
    public boolean takesTyping() {
        return page != Page.LIBRARY && page != Page.DUTIES;
    }

    @Override
    public boolean wantsEscape() {
        return picker.isOpen() || choosing || page == Page.PROJECT || session.busy();
    }

    @Override
    public void draw(final GuiGraphics graphics, final Font font, final ISkin skin, final int x, final int y,
                     final int width, final int height, final int mouseX, final int mouseY) {
        session.tick();
        if (!told) {
            // The first time an agent is opened, before anything leaves the game, the player is told what will.
            told = true;
            FirstRunScreen.before(brand, session);
        }
        final boolean asks = session.run().wanted().isPresent();
        if (asks && !asked && (page == Page.LIBRARY || page == Page.DUTIES)) {
            // It waits for a yes, which stands in the chat.
            page = Page.CHAT;
        }
        asked = asks;
        pen.begin(graphics, font, mouseX, mouseY);
        final WindowLook.Colours c = WindowLook.of(brand);
        layout = new WindowLayout(width, height, session.project().isPresent() && page != Page.PROJECT);
        pen.fade(x, y, width, height, c.main(), c.mainLow());
        if (layout.side() > 0) {
            side.draw(pen, c, x, y, height, page);
        }
        final int middle = x + layout.side();
        head(c, middle, y, width - layout.side() - layout.panel());
        switch (page) {
            case LIBRARY -> library.draw(pen, c, x + layout.middleX(), y + WindowLayout.HEAD + 9,
                    layout.middleWidth(), height - WindowLayout.HEAD - 12);
            case DUTIES -> duties.draw(pen, c, x + layout.middleX(), y + WindowLayout.HEAD + 7, layout.middleWidth(),
                    height - WindowLayout.HEAD - 11);
            case PROJECT -> projects.form(pen, c, x + layout.middleX(), y + WindowLayout.HEAD + 8,
                    layout.middleWidth(), height - WindowLayout.HEAD - 14, () -> page = Page.CHAT);
            default -> chat(c, x, y);
        }
        if (layout.panel() > 0) {
            projects.panel(pen, c, x + width - layout.panel(), y, layout.panel(), height, () -> page = Page.PROJECT);
        }
        if (choosing) {
            pen.above(() -> models(c, middle, y));
        }
        if (picker.isOpen()) {
            pen.above(() -> picker.draw(pen, c, x + layout.middleX(), y + WindowLayout.HEAD + 4,
                    layout.middleWidth(), height - WindowLayout.HEAD - 56));
        }
    }

    @Override
    public void mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (button != 0) {
            return;
        }
        // Whatever is clicked beside the list of models, or on it, is done with it.
        final boolean was = choosing;
        pen.click(mouseX, mouseY);
        choosing = choosing && !was;
    }

    @Override
    public boolean mouseScrolled(final double delta) {
        if (side.over(pen)) {
            side.scroll(delta > 0 ? -1 : 1);
        } else if (picker.isOpen()) {
            picker.scroll(delta > 0 ? -1 : 1);
        } else if (page == Page.LIBRARY) {
            library.scroll(delta > 0 ? -1 : 1);
        } else if (page == Page.DUTIES) {
            duties.scroll(delta > 0 ? -1 : 1);
        } else if (page != Page.PROJECT) {
            conversation.scroll(delta > 0 ? 24 : -24);
        }
        return true;
    }

    @Override
    public boolean keyPressed(final int key, final int scanCode, final int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            return escape();
        }
        // While there is a box to write in every key is this window's: a letter is no shortcut of another mod's.
        if (page == Page.PROJECT) {
            projects.key(key, modifiers);
            return true;
        }
        if (page == Page.LIBRARY || page == Page.DUTIES) {
            return false;
        }
        final boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        if (enter && (modifiers & GLFW.GLFW_MOD_SHIFT) == 0) {
            send();
        } else {
            composer.input().key(key, modifiers);
        }
        return true;
    }

    @Override
    public boolean charTyped(final char typed) {
        if (page == Page.PROJECT) {
            projects.typed(typed);
            return true;
        }
        if (page == Page.LIBRARY || page == Page.DUTIES) {
            page = Page.CHAT;
        }
        composer.input().typed(typed);
        return true;
    }

    @Override
    public void closed() {
        session.close();
        pictures.close();
    }

    /** What it is open on. */
    public AgentSession session() {
        return session;
    }

    /** Writes that and sends it, as the player does, for a test. */
    public void say(final String words) {
        composer.input().editor().set(words);
        send();
    }

    void send() {
        final Optional<Wanted> wanted = session.run().wanted();
        final InputBox input = composer.input();
        if (wanted.isPresent()) {
            // What is written while the agent waits for a yes is what it is told instead of one.
            if (!input.editor().isEmpty()) {
                wanted.get().answer(Wanted.Reply.NO, input.editor().take(), Util.getNanos());
            }
            return;
        }
        if (session.busy() || !composer.ready()) {
            return;
        }
        final String words = input.editor().take();
        session.ask(page == Page.IMAGES ? PICTURE + words : words, List.copyOf(composer.attached()));
        composer.attached().clear();
        conversation.toEnd();
    }

    /** Begins a new conversation, in that project or in none. */
    void begin(@Nullable final ChatShelf.Project in, final Page fresh) {
        session.begin(in);
        turned(fresh);
    }

    void open(final ChatShelf.Chat chat) {
        session.open(chat);
        turned(Page.CHAT);
    }

    void delete(final ChatShelf.Chat chat) {
        session.delete(chat);
        conversation.clear();
    }

    void show(final Page other) {
        page = other;
        choosing = false;
        if (other == Page.LIBRARY) {
            pictures.again();
        }
    }

    /** Has the player write a project down, a new one when there is none. */
    void write(@Nullable final ChatShelf.Project project) {
        projects.write(project);
        choosing = false;
        page = Page.PROJECT;
    }

    /** Puts the words something begins with in the box, for the player to go on with. */
    void starts(final StartTexts.Start start) {
        composer.input().editor().set(AgentTexts.say(start.words()));
    }

    /** Begins a chat with those words in the box, for the player to finish. */
    void writes(final String words) {
        begin(null, Page.CHAT);
        composer.input().editor().set(words);
    }

    /** Has the player pick a file to go with what they write. */
    void pick() {
        picker.open(session.folder());
    }

    void providers() {
        Minecraft.getInstance().execute(() -> ProvidersScreen.open(session.model(), session.link()));
    }

    private void turned(final Page fresh) {
        composer.attached().clear();
        conversation.clear();
        projects.changed();
        choosing = false;
        page = fresh;
    }

    private boolean escape() {
        if (picker.isOpen()) {
            picker.close();
        } else if (choosing) {
            choosing = false;
        } else if (page == Page.PROJECT) {
            page = Page.CHAT;
        } else if (session.busy()) {
            session.stop();
        } else {
            return false;
        }
        return true;
    }

    private void attach(final String path) {
        session.link().work(DoWork.Kind.READ, path, "", null, done -> {
            if (done.ok()) {
                picker.close();
                composer.attached().removeIf(file -> file.path().equals(path));
                composer.attached().add(new AgentRun.Attached(path, done.text()));
            } else {
                picker.says(done.text());
            }
        });
    }

    /* What the window shows, how full the conversation is, and which model answers: a click picks another. */
    private void head(final WindowLook.Colours c, final int x, final int y, final int w) {
        final int left = x + WindowLayout.MARGIN;
        int right = x + w - WindowLayout.MARGIN + 2;
        final boolean blank = page == Page.CHAT && session.entries().isEmpty();
        if (!blank) {
            pen.fill(x, y + WindowLayout.HEAD - 1, w, 1, c.edge());
        }
        if (page == Page.LIBRARY) {
            pen.bold(AgentTexts.say(AgentTexts.LIBRARY), left, y + 10, c.ink());
            pen.smallTo(library.told(), right, y + 11, c.dim());
            return;
        }
        if (page == Page.DUTIES) {
            pen.bold(AgentTexts.say(DutyTexts.AT_WORK), left, y + 10, c.ink());
            pen.smallTo(AgentTexts.say(DutyTexts.COUNT, session.duties().all().size()), right, y + 11, c.dim());
            return;
        }
        if (brand == Brand.BRENT) {
            right = chip(c, right, y + 6);
            if (!blank) {
                right = meter(c, right - 12, y + 9);
                pen.bold(pen.cutBold(called(), right - left - 10), left, y + 10, c.ink());
            }
            return;
        }
        final String shown = session.model().shown();
        final int wide = pen.boldWidth(shown);
        if (pen.over(left - 4, y + 6, wide + 18, 15)) {
            pen.fill(left - 4, y + 6, wide + 18, 15, c.sel());
        }
        pen.bold(shown, left, y + 10, c.ink());
        Icon.DOWN.draw(pen, left + wide + 5, y + 12, c.dim(), c.dim());
        pen.spot(left - 4, y + 6, wide + 18, 15, () -> choosing = !choosing);
        if (brand == Brand.ORION) {
            meter(c, right, y + 9);
        }
    }

    private String called() {
        return page == Page.PROJECT ? AgentTexts.say(AgentTexts.EDIT_PROJECT)
                : session.project().map(ChatShelf.Project::name).orElseGet(() -> session.title().isEmpty()
                        ? AgentTexts.say(AgentTexts.NEW_CHAT) : session.title());
    }

    /* The model that answers, on a button that ends there; where it begins. */
    private int chip(final WindowLook.Colours c, final int right, final int y) {
        final String shown = session.model().shown();
        final int wide = pen.width(shown) + 31;
        final int x = right - wide;
        pen.box(x, y, wide, 15, pen.over(x, y, wide, 15) ? c.sel() : c.field(), c.edge());
        Marks.draw(pen.graphics(), brand, x + 5, y + 3, 1);
        pen.words(shown, x + 17, y + 4, c.ink());
        Icon.DOWN.draw(pen, right - 10, y + 6, c.dim(), c.dim());
        pen.spot(x, y, wide, 15, () -> choosing = !choosing);
        return x;
    }

    /* How much of its window the conversation takes, ending there; where what tells it begins. */
    private int meter(final WindowLook.Colours c, final int right, final int y) {
        final long window = session.run().window();
        if (window <= 0L) {
            return right;
        }
        final long used = session.run().used();
        final String words = AgentTexts.say(AgentTexts.CONTEXT, Tokens.shown(used), Tokens.shown(window));
        final int full = Math.clamp(METER * used / window, 1, METER);
        // What the conversation cost so far, as its providers count it, where the player points at how full it is.
        final AgentRun.Spent spent = session.run().spent();
        final boolean over = pen.over(right - METER - 4, y - 2, METER + 6, 16) && spent.asks() > 0;
        pen.smallTo(over ? AgentTexts.say(AgentTexts.SPENT, spent.asks(), Tokens.shown(spent.tokens())) : words, right,
                y, c.dim());
        pen.fill(right - METER, y + 9, METER, 3, c.edge());
        pen.glowDeep(right - METER, y + 9, full, 3, c);
        return right - Math.max(METER, pen.smallWidth(words));
    }

    private void models(final WindowLook.Colours c, final int middle, final int y) {
        final int most = layout.width() - layout.side() - layout.panel() - 2 * WindowLayout.MARGIN;
        final int w = models.wide(pen, most);
        final int x = brand == Brand.BRENT ? middle + WindowLayout.MARGIN + most + 2 - w
                : middle + WindowLayout.MARGIN - 4;
        models.draw(pen, c, x, y + 23, w, () -> choosing = false);
    }

    private void chat(final WindowLook.Colours c, final int x, final int y) {
        final int left = x + layout.middleX();
        final int w = layout.middleWidth();
        final int lines = layout.lines();
        int top = y + WindowLayout.HEAD;
        if (session.sharing()) {
            strip(c, x + layout.side(), top - 1, layout.width() - layout.side() - layout.panel());
            top += STRIP;
        }
        if (session.entries().isEmpty() && !session.busy()) {
            final int wide = Math.min(WindowLayout.HOME, w);
            home.draw(pen, c, left, top, w, y + layout.height() - top - 8, composer.tall(pen, wide, lines),
                    (atX, atY, atW) -> composer.draw(pen, c, atX, atY, atW, lines, page));
            return;
        }
        final Optional<Wanted> wanted = session.run().wanted();
        final int boxY = y + layout.inputY(composer.tall(pen, w, lines));
        // The card stands between the head and the box; where it takes more than that, it stands over the box.
        final int room = boxY - 6 - top - 2;
        final int card = wanted.map(want -> asking.tall(want, pen, w, room)).orElse(0);
        final int cardY = Math.max(top + 2, boxY - 6 - card);
        final int status = wanted.isEmpty() && session.busy() ? STATUS : 0;
        final int end = (card > 0 ? cardY : boxY) - 6 - status;
        conversation.draw(pen, c, left, top + 6, w, Math.max(10, end - top - 6));
        if (status > 0) {
            pen.beat(left, end + 6, c);
            pen.words(pen.cut(doing(), w - 20), left + 18, end + 3, c.dim());
        }
        composer.draw(pen, c, left, boxY, w, lines, page);
        wanted.ifPresent(want -> pen.above(() -> asking.draw(want, pen, c, left, cardY, w, room)));
    }

    /* While the screen is shared it is told over everything, with the way to stop. */
    private void strip(final WindowLook.Colours c, final int x, final int y, final int w) {
        pen.glowDeep(x, y, w, STRIP, c);
        pen.fill(x + WindowLayout.MARGIN, y + 4, 5, 5, c.onAccent());
        pen.words(AgentTexts.say(AgentTexts.SHARING), x + WindowLayout.MARGIN + 10, y + 3, c.onAccent());
        final String stop = AgentTexts.say(AgentTexts.STOP);
        final int right = x + w - WindowLayout.MARGIN;
        pen.wordsTo(stop, right, y + 3, c.onAccent());
        pen.spot(right - pen.width(stop) - 5, y, pen.width(stop) + 10, STRIP, () -> session.sharing(false));
    }

    private String doing() {
        final AgentRun run = session.run();
        return switch (run.state()) {
            case QUEUED -> run.before() == 0 ? AgentTexts.say(AgentTexts.QUEUED_NEXT)
                    : AgentTexts.say(AgentTexts.QUEUED, run.before());
            case ACTING -> AgentTexts.say(AgentTexts.WORKING, brand.shown());
            default -> AgentTexts.say(AgentTexts.THINKING, brand.shown());
        };
    }
}
