---
section: terminals
order: 10
icon: minecraft:feather
---
# Brent Code

Brent for the terminal. It stays open, works in the folder you started it in, and writes and builds programs there. Install the package brent, then type `brent`, or `brent "what you want done"`.

## Plan mode

Shift and Tab turn plan mode on. In it Brent reads and plans and can change nothing, whatever it says. When its plan is ready you accept it, letting it edit files freely or asking before each edit, or send it back to plan. The line you write on is blue for as long as it lasts.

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
| `/exit` | Gives the prompt back |
| `@file` | Adds a file to what you ask |

Escape stops what goes on. Control and C stop it too, and a second time leave.
