/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.act;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.jstech.agents.duty.Duty;
import dev.jstech.agents.duty.Hears;
import dev.jstech.agents.model.AgentModels;
import dev.jstech.agents.model.Brand;
import dev.jstech.agents.model.Effort;
import dev.jstech.agents.talk.Nesting;
import dev.jstech.agents.talk.Piece;
import dev.jstech.agents.talk.ToolSpec;
import dev.jstech.agents.text.Plain;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** The tools the agents are told of, and what they ask for with them read as an {@link Act}. */
public final class Tools {

    private static final String LIST = "list_files";
    private static final String READ = "read_file";
    private static final String SEARCH = "search_files";
    private static final String WRITE = "write_file";
    private static final String EDIT = "edit_file";
    private static final String DELETE = "delete_file";
    private static final String FOLDER = "make_folder";
    private static final String RUN = "run_command";
    private static final String CHECK = "check_command";
    private static final String SCREEN = "look_at_screen";
    private static final String WINDOW = "look_at_window";
    private static final String PICTURE = "make_picture";
    private static final String PLAN = "present_plan";
    private static final String DELEGATE = "delegate";
    private static final String AGENTS = "list_agents";
    private static final String ASK = "ask_agent";
    private static final String DEPLOY = "deploy_agent";
    private static final String RETIRE = "retire_agent";
    private static final String REPORT = "report";
    private static final String MANUAL = "read_manual";

    private static final int MOST_STEPS = 12;
    private static final int MOST_STEP = 240;
    private static final int MOST_SOUGHT = 400;
    private static final int MOST_NAME = 24;
    /* The most lines a command is given to read, and the longest an agent waits for one in one go, in seconds. */
    private static final int MOST_INPUT = 200;
    private static final int LONGEST_WAIT = 600;
    /* An agent's name alone, or with the full name of the computer it works on. */
    private static final Pattern ADDRESS = Pattern.compile(
            "[A-Za-z0-9](?:[A-Za-z0-9-]{0,30}[A-Za-z0-9])?(?:@[A-Za-z0-9](?:[A-Za-z0-9.-]{0,253}[A-Za-z0-9])?)?");

    private static final ToolSpec LISTS = new ToolSpec(LIST, "Lists the files and folders in a folder of this "
            + "computer.",
            object("\"path\":" + text("The folder. The folder you are working in when left out."), ""));
    private static final ToolSpec READS = new ToolSpec(READ,
            "Reads a text file of this computer. Each line comes with its number before it; the numbers are not in the"
                    + " file. Read a file before you change it.",
            object("\"path\":" + text("The file.") + ",\"from\":" + number("The first line to read, counted from 1.")
                    + ",\"lines\":" + number("How many lines to read; all of them when left out."), "\"path\""));
    private static final ToolSpec SEARCHES = new ToolSpec(SEARCH,
            "Finds the lines that hold a text, in every text file of a folder and the folders in it.",
            object("\"text\":" + text("What to look for, as it is written; case does not matter.") + ",\"path\":"
                    + text("The folder. The folder you are working in when left out."), "\"text\""));
    private static final ToolSpec WRITES = new ToolSpec(WRITE,
            "Writes a whole file, making it when there is none. To change part of a file that exists, use edit_file. The"
                    + " player is asked first.",
            object("\"path\":" + text("The file.") + ",\"content\":" + text("All it will hold."),
                    "\"path\",\"content\""));
    private static final ToolSpec EDITS = new ToolSpec(EDIT,
            "Changes part of a file: puts new text in the place of a text that stands in it exactly once. The player is"
                    + " shown the change and asked first.",
            object("\"path\":" + text("The file.") + ",\"old\":"
                    + text("The text to replace, exactly as it stands in the"
                    + " file, with enough around it to stand there once. No line numbers.") + ",\"new\":"
                    + text("What takes its place."), "\"path\",\"old\",\"new\""));
    private static final ToolSpec DELETES = new ToolSpec(DELETE, "Deletes a file. The player is asked first.",
            object("\"path\":" + text("The file."), "\"path\""));
    private static final ToolSpec FOLDERS = new ToolSpec(FOLDER, "Makes a folder. The player is asked first.",
            object("\"path\":" + text("The folder."), "\"path\""));
    private static final ToolSpec RUNS = new ToolSpec(RUN,
            "Types one line at this computer's prompt, in the folder you are working in, and gives back what it "
                    + "printed."
                    + " Programs that take the whole screen do not run here. One still running after ten minutes, or"
                    + " that prints nothing for a minute, goes on in the background, as one asked for there does from"
                    + " the start: its number comes back, and check_command looks at it. The player is asked first.",
            object("\"command\":" + text("The line, as it would be typed.") + ",\"input\":{\"type\":\"array\","
                    + "\"items\":{\"type\":\"string\"},\"description\":\"What to type to the program it starts, a line"
                    + " each time it asks for one: a program that reads lines is stopped once there are none"
                    + " left.\"},\"background\":{\"type\":\"boolean\",\"description\":\"Whether to leave it running and"
                    + " go on at once, for what takes long.\"}", "\"command\""));
    private static final ToolSpec CHECKS = new ToolSpec(CHECK,
            "Looks at a command left running in the background: what it printed since you looked last, and whether it is"
                    + " over. Waits for its end first for as long as you say, so nothing has to be run to pass the"
                    + " time.",
            object("\"run\":" + number("Its number.") + ",\"wait_seconds\":" + number("How long to wait for its end,"
                    + " 600 at most; 0 only looks.") + ",\"until\":" + text("The wait is over too once it prints"
                    + " this.") + ",\"stop\":{\"type\":\"boolean\",\"description\":\"Whether to stop it.\"}",
                    "\"run\""));
    private static final ToolSpec MANUALS = new ToolSpec(MANUAL,
            "Reads the game's manuals, which are about every machine, block, program, command and language in it. Give a"
                    + " page's title to have the whole page, or a few words to have the pages that speak of them.",
            object("\"words\":" + text("A page's title, or what to look for: iql query, make a site, ssh."),
                    "\"words\""));
    private static final ToolSpec SCREENS = new ToolSpec(SCREEN,
            "Looks at what is on this computer's screen now. The picture comes with the answer.", object("", ""));
    private static final ToolSpec WINDOWS = new ToolSpec(WINDOW,
            "Looks at one window open on this computer's desktop, as the player sees it: its picture, a sketch of it in"
                    + " letters, and, of a program written here, everything in it with its place and what it says. Use"
                    + " it on every program with a window that you make or change, before you say it is done.",
            object("\"title\":" + text("What the window is called, or some words of it; when left out, the names of"
                    + " the windows open come back."), ""));
    private static final ToolSpec PICTURES = new ToolSpec(PICTURE,
            "Makes a picture and shows it to the player, who may save it or hang it as the wallpaper. Describe it in"
                    + " words, and draw it as well: the drawing is what is shown when no model of pictures is set up.",
            object("\"name\":" + text("A short name for its file, with no ending: base-at-sunset.")
                    + ",\"description\":"
                    + text("What it shows, in detail.") + ",\"wide\":{\"type\":\"boolean\",\"description\":"
                    + "\"Whether it is wide, as a wallpaper or a banner is, rather than square.\"},\"drawing\":"
                    + text("The picture drawn as pixel art, one shape a line, each over the ones before it, on a "
                            + "canvas of"
                    + " 128 by 72 when wide and 96 by 96 when not. The shapes: sky #top #bottom | rect x y w h "
                            + "#colour |"
                    + " circle x y r #colour | line x0 y0 x1 y1 #colour | poly #colour x y x y x y ... | dots "
                            + "#colour x y"
                    + " x y ... Colours are #rrggbb. Use twenty shapes or more, for depth and detail."),
                    "\"name\",\"description\",\"drawing\""));
    private static final ToolSpec PLANS = new ToolSpec(PLAN,
            "Shows the player your plan for their request and waits for them to accept it. Use it in plan mode, "
                    + "once you"
                    + " have read what you need.",
            object("\"steps\":{\"type\":\"array\",\"items\":{\"type\":\"string\"},\"description\":\"The steps in order,"
                    + " each one short sentence: twelve at most.\"}", "\"steps\""));
    private static final ToolSpec DELEGATES = new ToolSpec(DELEGATE,
            "Hands a part of the work to a helper that works on its own and comes back with what it found. Several "
                    + "asked"
                    + " for at once work at once. A helper knows nothing of this conversation: say all it needs. It"
                    + " changes no files.",
            object("\"name\":" + text("One word for what it does: explore, check.") + ",\"task\":"
                    + text("What to do, and what to come back with.")
                            + ",\"commands\":{\"type\":\"boolean\",\"description\""
                    + ":\"Whether it may run commands besides reading files, as to build and test.\"}",
                    "\"name\",\"task\""));

    private static final ToolSpec LISTS_AGENTS = new ToolSpec(AGENTS,
            "Lists the other agents you can ask for something: those of this computer, and those deployed on this"
                    + " network and on the federated ones, each with its address and what it does. It names every"
                    + " federated network too.", object("", ""));
    private static final ToolSpec ASKS = new ToolSpec(ASK,
            "Asks another agent for something and gives back its answer. It knows nothing of this conversation: say all"
                    + " it needs. Ask one of this computer by its name (brent, gft, orion): it can look at files, and"
                    + " gft can draw. Ask a deployed one by the address list_agents gives.",
            object("\"to\":" + text("Who: brent, or stock-keeper@pc-3fa2c1.ores-network.com.") + ",\"message\":"
                    + text("What you ask of it, or tell it."), "\"to\",\"message\""));
    private static final ToolSpec DEPLOYS = new ToolSpec(DEPLOY,
            "Leaves an agent at work on its own, on this computer or another of this network, after the player is gone."
                    + " Each time it wakes it does what its instructions say, with a run_command, a folder and notes of"
                    + " its own, and it may ask other deployed agents. It can ask the player nothing, so give it every"
                    + " command its work takes and no other. After it reads what a stranger wrote, a web page or an"
                    + " answer of somebody else's agent, it can only look until it wakes again. The player is asked"
                    + " first.",
            object("\"name\":" + text("What it is called: small letters, digits and hyphens, as stock-keeper.")
                    + ",\"instructions\":" + text("What it does each time it wakes, whole: what to look at, what to do"
                    + " about it and with which statements, whom to write to, when to report.")
                    + ",\"every_minutes\":" + number("Minutes from one time to the next; 0 to wake only for letters.")
                    + ",\"letters_from\":{\"type\":\"string\",\"enum\":[\"nobody\",\"mine\",\"network\",\"anybody\"],"
                    + "\"description\":\"Whose agents may write to it, which wakes it to answer: the player's own"
                    + " (mine), any on this network, or anybody who reaches it. To a stranger it only answers what a"
                    + " look at the stock tells.\"},\"commands\":{\"type\":\"array\",\"items\":{\"type\":\"string\"},"
                    + "\"description\":\"The commands it may type. A statement of IQL counts by its verb: iql query"
                    + " looks, iql craft crafts, and one that sends names the network it sends to: iql send 'Base B'."
                    + " Sending all there is of everything is never let. The others count by their first word: dir."
                    + "\"},\"folders\":{\"type\":\"array\",\"items\":{\"type\":\"string\"},\"description\":"
                    + "\"Folders it may read and write in besides its own; no whole disk.\"},\"computer\":"
                    + text("The other computer it works on, by its name on this network; this one when left out."),
                    "\"name\",\"instructions\",\"every_minutes\",\"letters_from\",\"commands\""));
    private static final ToolSpec RETIRES = new ToolSpec(RETIRE,
            "Takes a deployed agent of the player's off its work for good. The player is asked first.",
            object("\"name\":" + text("Its name, or its address when it is on another computer."), "\"name\""));
    private static final ToolSpec REPORTS = new ToolSpec(REPORT,
            "Tells your player something they should know now, on this computer's screen and in their log. Say it only"
                    + " when something is wrong or needs them: what you say last is kept in your log anyway.",
            object("\"message\":" + text("What there is to know, in a sentence or two.") + ",\"urgent\":{\"type\":"
                    + "\"boolean\",\"description\":\"Whether it cannot wait: it reaches their phone too.\"}",
                    "\"message\""));
    private static final List<ToolSpec> ALL = List.of(LISTS, READS, SEARCHES, WRITES, EDITS, DELETES, FOLDERS, RUNS,
            CHECKS, WINDOWS, SCREENS, PICTURES, PLANS, DELEGATES, LISTS_AGENTS, ASKS, DEPLOYS, RETIRES, REPORTS,
            MANUALS);
    private static final List<String> SHOWN = List.of("path", "command", "to", "name", "computer", "title");
    /* What a deployed agent is given where its player gave no number. */
    private static final int USUAL_MINUTES = 10;
    private static final UUID NOBODY = new UUID(0L, 0L);

    private Tools() {
    }

    /** The tools that agent has: the same all through a conversation. */
    public static List<ToolSpec> of(final Brand brand, final boolean terminal) {
        final List<ToolSpec> out = new ArrayList<>(List.of(LISTS, READS, SEARCHES, WRITES, EDITS, DELETES, FOLDERS,
                RUNS, CHECKS, WINDOWS));
        if (brand == Brand.BRENT && terminal) {
            out.add(PLANS);
            out.add(DELEGATES);
        }
        if (brand == Brand.GFT) {
            out.add(PICTURES);
        }
        if (brand == Brand.ORION) {
            out.add(SCREENS);
        }
        out.addAll(List.of(LISTS_AGENTS, ASKS, DEPLOYS, RETIRES, MANUALS));
        return List.copyOf(out);
    }

    /** The tools of an agent of this computer while another one asks it for something. */
    public static List<ToolSpec> ofColleague(final Brand brand) {
        return switch (brand) {
            case BRENT -> List.of(LISTS, READS, SEARCHES, MANUALS);
            case GFT -> List.of(LISTS, READS, SEARCHES, MANUALS, PICTURES);
            case ORION -> List.of(LISTS, READS, SEARCHES, MANUALS, SCREENS);
        };
    }

    /** The tools of an agent that works on its own, with nobody to ask. */
    public static List<ToolSpec> ofDuty() {
        return List.of(LISTS, READS, SEARCHES, WRITES, EDITS, RUNS, CHECKS, LISTS_AGENTS, ASKS, REPORTS);
    }

    /** The tools of such an agent while it answers somebody it was not told to trust. */
    public static List<ToolSpec> ofStranger() {
        return List.of(RUNS, REPORTS);
    }

    /** Those of {@code wanted} the agents have, as they are here, whatever else was said of them. */
    public static List<ToolSpec> known(final List<ToolSpec> wanted) {
        return ALL.stream().filter(each -> wanted.stream().anyMatch(one -> one.name().equals(each.name()))).toList();
    }

    /** The tools of a helper an agent hands work to. */
    public static List<ToolSpec> ofHelper(final boolean runs) {
        return runs ? List.of(LISTS, READS, SEARCHES, MANUALS, RUNS, CHECKS, WINDOWS)
                : List.of(LISTS, READS, SEARCHES, MANUALS);
    }

    /** What was asked for, read; an {@link Act.Unreadable} when it makes no sense, for the model to be told so. */
    public static Act read(final Piece.Asks asks) {
        final JsonObject in;
        if (Nesting.isDeep(asks.input())) {
            return new Act.Unreadable("The input does not read as JSON.");
        }
        try {
            final JsonElement read = JsonParser.parseString(asks.input());
            if (!read.isJsonObject()) {
                return new Act.Unreadable("The input has to be a JSON object.");
            }
            in = read.getAsJsonObject();
        } catch (final JsonParseException wrong) {
            return new Act.Unreadable("The input does not read as JSON.");
        }
        return switch (asks.tool()) {
            case LIST -> new Act.ListFiles(said(in, "path"));
            case READ -> needing(in, new Act.ReadFile(said(in, "path"), count(in, "from"), count(in, "lines")), "path");
            case SEARCH -> said(in, "text").length() > MOST_SOUGHT
                    ? new Act.Unreadable("Look for " + MOST_SOUGHT + " letters at most.")
                    : needing(in, new Act.SearchFiles(said(in, "path"), said(in, "text")), "text");
            // Told apart from an empty text: a file is only emptied by one that says so.
            case WRITE -> holding(in, needing(in, new Act.WriteFile(said(in, "path"), said(in, "content")), "path"),
                    "content");
            case EDIT -> holding(in, needing(in, new Act.EditFile(said(in, "path"), said(in, "old"), said(in, "new")),
                    "path", "old"), "old", "new");
            case DELETE -> needing(in, new Act.DeleteFile(said(in, "path")), "path");
            case FOLDER -> needing(in, new Act.MakeFolder(said(in, "path")), "path");
            case RUN -> run(in);
            case CHECK -> count(in, "run") < 1 ? new Act.Unreadable("It needs \"run\", the number the command was"
                    + " given.") : new Act.CheckRun(count(in, "run"), Math.min(LONGEST_WAIT, count(in,
                    "wait_seconds")), said(in, "until").strip(), flag(in, "stop"));
            case SCREEN -> new Act.SeeScreen();
            case WINDOW -> needing(in, new Act.SeeWindow(said(in, "title").strip()));
            case MANUAL -> said(in, "words").length() > MOST_SOUGHT
                    ? new Act.Unreadable("Look for " + MOST_SOUGHT + " letters at most.")
                    : needing(in, new Act.LookUp(said(in, "words").strip()), "words");
            case PICTURE -> needing(in, new Act.MakePicture(said(in, "name"), said(in, "description"),
                    flag(in, "wide"), said(in, "drawing"), false), "name");
            case PLAN -> steps(in);
            case DELEGATE -> needing(in, new Act.Delegate(named(said(in, "name")), said(in, "task"),
                    flag(in, "commands")), "name", "task");
            case AGENTS -> new Act.ListAgents();
            case ASK -> ADDRESS.matcher(said(in, "to").strip()).matches()
                    ? needing(in, new Act.AskAgent(said(in, "to").strip(), said(in, "message")), "message")
                    : new Act.Unreadable("\"to\" has to be a name, or an address as list_agents gives them.");
            case DEPLOY -> needing(in, deploy(duty(in)), "name", "instructions");
            case RETIRE -> needing(in, new Act.Retire(said(in, "name").strip()), "name");
            case REPORT -> needing(in, new Act.Report(said(in, "message"), flag(in, "urgent")), "message");
            default -> new Act.Unreadable("There is no tool called " + asks.tool() + ".");
        };
    }

    /* A line for the prompt, and those it is given to read, which the player is shown too before they say yes. */
    private static Act run(final JsonObject in) {
        final List<String> input = new ArrayList<>();
        if (in.get("input") instanceof JsonArray given) {
            given.forEach(each -> {
                if (each.isJsonPrimitive()) {
                    input.add(each.getAsString().replace('\n', ' ').replace('\t', ' '));
                }
            });
        } else if (!said(in, "input").isEmpty()) {
            said(in, "input").lines().map(each -> each.replace('\t', ' ')).forEach(input::add);
        }
        if (input.size() > MOST_INPUT) {
            return new Act.Unreadable("\"input\" has " + MOST_INPUT + " lines at most.");
        }
        if (!input.stream().allMatch(Plain::isVisible)) {
            return new Act.Unreadable("\"input\" holds characters nobody can see. Write it without them.");
        }
        return needing(in, new Act.RunCommand(said(in, "command").replace('\n', ' ').replace('\t', ' ').strip(),
                input, flag(in, "background")), "command");
    }

    /* One that could not work is sent back to who proposes it, before the player is asked anything. */
    private static Act deploy(final Duty duty) {
        return duty.wrong().<Act>map(Act.Unreadable::new).orElseGet(() -> new Act.Deploy(duty));
    }

    /* On the smallest model and with no id yet: whoever has it deployed says which model it runs on. */
    private static Duty duty(final JsonObject in) {
        final int every = in.has("every_minutes") ? count(in, "every_minutes") : USUAL_MINUTES;
        return new Duty(NOBODY, said(in, "name").strip().toLowerCase(Locale.ROOT), said(in, "instructions"), every,
                Hears.of(said(in, "letters_from")).orElse(Hears.NOBODY), words(all(in, "commands")),
                all(in, "folders"), AgentModels.ALL.getFirst().id(), Effort.MEDIUM, said(in, "computer").strip(),
                false);
    }

    /* What it asks leave to type, by the words leave is given by, however much of a line it wrote. */
    private static List<String> words(final List<String> commands) {
        return commands.stream().flatMap(each -> CommandWords.leave(each).stream()).distinct().toList();
    }

    private static List<String> all(final JsonObject in, final String key) {
        final List<String> out = new ArrayList<>();
        if (in.has(key) && in.get(key).isJsonArray()) {
            for (final JsonElement each : in.getAsJsonArray(key)) {
                if (each.isJsonPrimitive() && !each.getAsString().isBlank()) {
                    out.add(each.getAsString().strip());
                }
            }
        }
        return out;
    }

    private static boolean flag(final JsonObject in, final String key) {
        return in.has(key) && in.get(key).isJsonPrimitive() && in.get(key).getAsBoolean();
    }

    private static Act needing(final JsonObject in, final Act act, final String... keys) {
        for (final String key : keys) {
            if (said(in, key).isBlank()) {
                return new Act.Unreadable("It needs \"" + key + "\".");
            }
        }
        // What a player is shown before they say yes has to be what is done, and these are names and lines of a prompt.
        for (final String key : SHOWN) {
            if (!Plain.isVisible(said(in, key).replace('\n', ' ').replace('\t', ' '))) {
                return new Act.Unreadable("\"" + key + "\" holds characters nobody can see. Write it without them.");
            }
        }
        return act;
    }

    /* Has those be texts of a length a file has: anything else there is a slip, and would write a file of nothing. */
    private static Act holding(final JsonObject in, final Act act, final String... keys) {
        for (final String key : keys) {
            if (!(in.get(key) instanceof JsonPrimitive text) || !text.isString()) {
                return new Act.Unreadable("It needs \"" + key + "\", as one text.");
            }
            if (text.getAsString().length() > Act.MOST_TEXT) {
                return new Act.Unreadable("\"" + key + "\" is more than a file holds.");
            }
        }
        return act;
    }

    /* A name a line of the screen takes: small letters, digits and hyphens. */
    private static String named(final String name) {
        final String plain = name.strip().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        final String one = plain.replaceAll("^-|-$", "");
        final String some = one.substring(0, Math.min(one.length(), MOST_NAME)).replaceAll("-$", "");
        return some.isEmpty() ? "helper" : some;
    }

    private static Act steps(final JsonObject in) {
        final List<String> steps = new ArrayList<>();
        if (in.get("steps") instanceof JsonArray given) {
            for (final JsonElement each : given) {
                if (each.isJsonPrimitive() && !each.getAsString().isBlank() && steps.size() < MOST_STEPS) {
                    final String step = each.getAsString().replace('\n', ' ').strip();
                    steps.add(whole(step));
                }
            }
        }
        return steps.isEmpty() ? new Act.Unreadable("It needs \"steps\".") : new Act.PresentPlan(steps);
    }

    /* A step as far as one is shown, ending with a whole word and saying that there was more. */
    private static String whole(final String step) {
        if (step.length() <= MOST_STEP) {
            return step;
        }
        final int space = step.lastIndexOf(' ', MOST_STEP - 3);
        return step.substring(0, space > MOST_STEP / 2 ? space : MOST_STEP - 3) + "...";
    }

    private static String said(final JsonObject in, final String key) {
        final JsonElement found = in.get(key);
        return found != null && found.isJsonPrimitive() ? found.getAsString() : "";
    }

    private static int count(final JsonObject in, final String key) {
        final JsonElement found = in.get(key);
        try {
            return found != null && found.isJsonPrimitive() ? Math.max(0, found.getAsInt()) : 0;
        } catch (final NumberFormatException noNumber) {
            return 0;
        }
    }

    private static String object(final String properties, final String required) {
        return "{\"type\":\"object\",\"properties\":{" + properties + "}"
                + (required.isEmpty() ? "" : ",\"required\":[" + required + "]") + "}";
    }

    private static String text(final String description) {
        return "{\"type\":\"string\",\"description\":\"" + description.replace("\"", "\\\"") + "\"}";
    }

    private static String number(final String description) {
        return "{\"type\":\"integer\",\"description\":\"" + description + "\"}";
    }
}
