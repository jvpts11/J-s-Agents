---
section: windows
order: 15
icon: minecraft:redstone_torch
---
# How hard it tries

The same agent can answer you in passing or go at a thing until it is done. Two choices decide which: the model, and its effort.

## Effort

Low, Medium, High, Extra and Max. Pick one under the models, at the top of a window, or with `/effort` in a terminal. The harder it tries, the longer it thinks before it answers, and the longer you wait. Left alone, a small or a middle model tries at Medium, and a large one at High.

Effort is how much it thinks, and no measure of how far it goes: whatever it is set to, an agent takes as many steps as the work needs, and an answer longer than your provider writes at once goes on by itself.

> [!DEFINE] Step
> One go of the agent at your question: it reads a file, or runs a command, and looks at what came of it. A question about the weather takes one, and a program that will not build takes dozens.

## What a larger model gives

A small model answers fast and holds few of its machine's tokens. A large one needs a room full of cards. The models come in four sizes:

- Small: Ode, GFT-6.7-Tiny, Orion-nano and Orion-flash-lite.
- Middle: Poem, GFT-6.7-Medium and Orion-flash.
- Large: Masterpiece, Epic, GFT-6.7-Large and Orion-pro.
- Largest: Legend, GFT-6.9-Big-Chungus and Orion-ultra.

And this is what the cards buy ({{table}}).

Table: What each size of model can do

| Size | What it can do |
| --- | --- |
| Small | Tries up to Medium, 2 helpers |
| Middle | Tries up to High, 3 helpers |
| Large | Tries up to Extra, 5 helpers |
| Largest | Tries up to Max, 8 helpers |

The helpers are Brent Code's alone ([](jsagents:brent_code)). A larger model also reads more of a file at a time, and forgets less when its conversation is compacted ([](jsagents:what_it_remembers)). From High on, a large one that wrote a lot, over three files or more or a long piece of one, has it looked over by a second pair of eyes before it tells you it is done, and mends what they find. You see it in the conversation as Second look. A command, a craft or a few changed lines go without one; ask Brent Code to have them checked, and it sends a helper.

> [!NOTE] The real model behind them is the one you set with your provider. Its own effort is set along with the game's, where the provider takes one. For the largest to be worth their room, give them the best real model you have.

> [!CAUTION] Each step is a request to your provider, and a long work takes hundreds of them. [[Esc]] stops it at any time, and one that only repeats itself is stopped for you.

Where a server's keys answer, the agent tries no harder than the server's owner lets it, High unless they changed it ([](jsagents:server_keys)).

> [!SEE] jsagents:goals, jsagents:what_it_remembers, jsagents:loading_models
