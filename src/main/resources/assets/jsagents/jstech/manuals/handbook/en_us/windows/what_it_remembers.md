---
section: windows
order: 18
icon: minecraft:cobweb
---
# What it remembers

An agent holds as much of a conversation as its context window, and what fills that window is what the agent itself writes. The files it reads and the words you say cost it nothing there. The bar at the top right, or at the foot of a terminal, says how full it is.

When the window is nearly full the conversation is compacted: the agent writes down on a page what it needs to go on, and lets go of the rest. It happens by itself, in the middle of the work if need be, and the work goes on from there. `/compact` does it when you say so.

What stays is told apart: your own words, the newest first, and the agent's notes on everything else.

A conversation you open again comes back with all that was said and done in it, but not with what the agent thought on the way, which is kept nowhere. The bar therefore says less than it did.

## What that costs it

Nobody is pressed into a page and comes out whole. Each time:

- it keeps fewer of your words, and shorter notes;
- it says sillier things while it works, and in Brent Code you can see it in Blot's face;
- every so many times it tries one step less hard, leads one helper less, and has nobody look over its work.

Table: How often it is compacted before it gets duller

| Size of the model | Times |
| --- | --- |
| Small, Middle | Each time |
| Large | Every second time |
| Largest | Every third time |

The sizes are those of [](jsagents:trying_harder). A model loaded with a longer window is compacted less often ([](jsagents:loading_models)), and that is what the memory of a large machine buys you in a long work.

`/clear` gives it all back: the agent begins with a clear head, and knows nothing of what was said. In a window, use Clear its head in the menu under the box, or Clear on the strip over Orion's conversation. The old conversation stays in the list, as worn as it was.

> [!NOTE] For work longer than a conversation, have the agent keep a file of notes in its folder. A file is not forgotten.

> [!DEFINE] Blot
> The drop of ink of Brent Code. It has seen things, up to eight times.

> [!SEE] jsagents:brent_code, jsagents:loading_models
