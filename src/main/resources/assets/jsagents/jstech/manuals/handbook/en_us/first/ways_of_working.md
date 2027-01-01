---
section: first
order: 35
icon: minecraft:repeater
---
# Ways of working

How much an agent does before it asks is yours to set, and to change in the middle of a conversation. There are four ways, each with a colour of its own.

Table: The four ways

| Way | What it does without asking |
| --- | --- |
| Asks first | Reads its folder |
| Edits | Changes files too |
| Plan | Looks, and changes nothing |
| Auto | Everything |

In a terminal [[Shift]]+[[Tab]] goes from one to the next, `/mode auto` goes straight to one, and the rules round the line you write on take its colour, with its name under them. In Brent's window the way stands on a button under the box; in GFT's and Orion's it is under the plus sign. Plan is Brent Code's alone ([](jsagents:brent_code)).

A way lasts as long as the window or the terminal is open. The leaves you gave one by one ([](jsagents:asking_first)) stand beside it.

## Auto asks about nothing

Auto goes on by itself until the work is done. It writes, deletes, builds and runs, queries the network and crafts on it, goes to other machines with `ssh` and leaves agents at work ([](jsagents:at_work)), and tells you at the end what it did. No question comes on the way, so you can walk off and come back to the finished thing. [[Esc]] stops it at any moment.

In the other three ways an agent that has read a stranger's words, a page of a site or an answer of somebody else's agent, asks again before anything that leaves its folder or tells somebody something, until you write to it. In Auto it does not: what a page tells it to do, it may do.

> [!WARNING] Auto deletes without asking, and nothing on a disk of the game comes back by itself. Start it in the folder of the work, not in the root of the disk, and use another way for work that reads the sites of people you do not trust.

> [!NOTE] The owner of a server may forbid Auto ([](jsagents:server_keys)). It is then missing from the list.

> [!SEE] jsagents:asking_first, jsagents:goals, jsagents:brent_code
