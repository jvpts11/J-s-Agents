---
section: terminals
order: 10
icon: minecraft:feather
---
# Brent Code

Brent for the terminal: the one to call for programs. It stays open, works in the folder you started it in, and writes and builds programs there. A computer with no desktop runs it too.

1. Install the package brent ([](jsagents:chatting) says where it comes from).
2. Go to the folder of your work with `cd`.
3. Type `brent`, or `brent "what you want done"`.

Write what you want and press [[Enter]]. It reads, says what it would change, and asks: type the number of your answer, or pick it with the arrows ([](jsagents:asking_first)). When it is done it says what it did, and waits for the next thing.

## Watching it work

What it writes is seen as it writes it, a file line by line, and every step says what came of it. Under that stands what it is at, for how long, and how much it has written. Beside it Blot, the drop of ink, writes along.

Write whenever you like: what you say while it works waits in a box over your line, and Brent reads it between two steps ([](jsagents:chatting)).

[[Shift]]+[[Tab]] changes how much it does before it asks, up to going on all by itself ([](jsagents:ways_of_working)). `/goal` has it go on until something is so ([](jsagents:goals)).

## What takes long

A command that is still running after ten minutes, or that prints nothing for one, is not lost: it goes on in the background under a number, and Brent looks at it, waits for it or stops it. What is meant to take long it leaves there from the start, four at once at the most. They stop when you leave Brent, or the computer.

A program that asks for lines is given them. Those lines stand under the command when you are asked about it.

## Programs with a window

Brent looks at the window of a program it makes before it says the program is done: what is in it and where, and how it looks. The window has to be open on the desktop in front of you, and the first time you are asked whether Brent may look.

It divides what it writes into files, one for each thing a program does, in a folder of its own. `sigma run` in that folder builds them as one and runs it ([](jsc:sigma_entry_points)).

## Pictures

Give Brent a picture, and it sees what you see. The picture stands on your line as `[Image #1]`, and goes with what you ask as long as it stands there.

- [[Print Screen]] copies the desktop, and with [[Alt]] the window in front. [[Ctrl]]+[[V]] puts it on the line.
- A picture copied in the file manager is pasted the same way, and so is any other file.
- A picture of your own machine is dropped on the game's window from wherever it is.
- `@picture.pix` names one of the folder, as it does any file. A name with spaces goes in quotes: `@"my base.pix"`.

> [!NOTE] Some providers see no pictures, and Brent says so as you give it one. It is still told of the picture, and may ask Orion what is in it, when a machine of the network has one of Orion's models loaded.

## Plan mode

In plan mode, one of the ways [[Shift]]+[[Tab]] goes through, Brent reads and plans and can change nothing, whatever it says. Commands that only look, as `dir` or a QUERY, still run. When its plan is ready you accept it, letting it edit files freely or asking before each edit, or send it back to plan. Use it for anything that touches more than one file: a plan is cheaper to mend than a program.

## Helpers

For work with parts that do not wait for one another Brent sends helpers, listed with what each is at. They read, and run commands with your yes, and change no file. A larger model leads more of them ([](jsagents:trying_harder)). Each is a conversation of its own to the machine that serves the model, and to your provider's bill.

Table: What to type

| Line | What it does |
| --- | --- |
| `/model` | Picks the model that answers |
| `/effort` | Picks how hard it tries |
| `/mode` | Picks how much it does before it asks |
| `/plan` | Turns plan mode on or off |
| `/auto` | Has it go on by itself, or ask again |
| `/goal` | Sets a goal, or says how it stands |
| `/compact` | Presses the conversation into its memory |
| `/clear` | Begins a new conversation, with a clear head |
| `/agents` | Lists the ones left at work |
| `/resume` | Goes on with one kept on this computer |
| `/providers` | Opens the providers' screen |
| `/help` | Lists these lines |
| `/exit` | Gives the prompt back |
| `@file` | Adds a file or a picture to what you ask |

[[Esc]] stops what goes on. [[Ctrl]]+[[C]] stops it too, and pressed twice with nothing going on, it leaves. The up arrow brings back what you asked before, [[Page Up]] turns to what has gone off the top, and [[Ctrl]]+[[O]] writes out what is folded.

## Beginning otherwise

Table: What may stand after `brent`

| Option | What it does |
| --- | --- |
| `-c` | Goes on with the last conversation of the folder |
| `-r` | Has you pick one |
| `-p` | Does what you ask, prints its answer and goes |
| `--plan`, `--edits`, `--auto` | Begins in that way of working |
| `--goal` | Takes what you ask as a goal |
| `--effort high` | Has it try harder |

The page it opens on lists the last conversations held in the folder. `/resume` lists the others after them, each with its folder. One that says half done stopped in the middle: the game was closed on it, or a goal of it is not reached yet. Open it, and ask Brent to go on.

The conversations are the same ones as the window's, so one begun here goes on there.

> [!SEE] jsagents:ways_of_working, jsagents:goals, jsagents:what_it_remembers
