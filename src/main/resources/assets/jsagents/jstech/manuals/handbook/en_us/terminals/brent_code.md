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

## Plan mode

[[Shift]]+[[Tab]] turns plan mode on. In it Brent reads and plans and can change nothing, whatever it says. When its plan is ready you accept it, letting it edit files freely or asking before each edit, or send it back to plan. The line you write on is blue for as long as it lasts. Use it for anything that touches more than one file: a plan is cheaper to mend than a program.

## Helpers

For work with parts that do not wait for one another Brent sends helpers, listed with what each is at. They read, and run commands with your yes, and change no file. A larger model leads more of them ([](jsagents:trying_harder)). Each is a conversation of its own to the machine that serves the model, and to your provider's bill.

Table: What to type

| Line | What it does |
| --- | --- |
| `/model` | Picks the model that answers |
| `/effort` | Picks how hard it tries |
| `/plan` | Turns plan mode on or off |
| `/clear` | Begins a new conversation |
| `/agents` | Lists the ones left at work |
| `/resume` | Goes on with one kept on this computer |
| `/providers` | Opens the providers' screen |
| `/help` | Lists these lines |
| `/exit` | Gives the prompt back |
| `@file` | Adds a file to what you ask |

[[Esc]] stops what goes on. [[Ctrl]]+[[C]] stops it too, and pressed twice with nothing going on, it leaves. The up arrow brings back what you asked before, and [[Page Up]] turns to what has gone off the top.

The conversations are the same ones as the window's, so one begun here goes on there.

> [!SEE] jsagents:asking_first, jsagents:trying_harder, jsagents:tome
