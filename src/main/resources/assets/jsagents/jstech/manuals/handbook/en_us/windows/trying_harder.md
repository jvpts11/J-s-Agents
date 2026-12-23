---
section: windows
order: 15
icon: minecraft:redstone_torch
---
# How hard it tries

The same agent can answer you in passing or go at a thing until it is done. Two choices decide which: the model, and its effort.

## Effort

Low, Medium, High, Extra and Max. Pick one under the models, at the top of a window, or with `/effort` in a terminal. The harder it tries, the longer it thinks before it answers, the more steps it takes over one question, and the longer you wait.

## What a larger model gives

A small model answers fast and holds few of its machine's tokens. A large one needs a room full of cards, and this is what they buy:

Table: What each size of model can do

| Size | Tries up to | Steps for a question | Helpers |
| --- | --- | --- | --- |
| Small: Ode, GFT-Tiny, Orion-nano | Medium | 20 | 2 |
| Middle: Poem, GFT-Medium, Orion-flash | High | 60 | 3 |
| Large: Masterpiece, Epic, GFT-Large, Orion-pro | Extra | 120 | 5 |
| The largest: Legend, Big-Chungus, Orion-ultra | Max | 300 | 8 |

A larger one also reads more of a file at a time. From High on, a large one has what it changed looked over by a second pair of eyes before it tells you it is done, and mends what they find. You see it in the conversation as Second look.

> [!NOTE] The real model behind them is the one you set with your provider. Its own effort is set along with the game's, where the provider takes one. For the largest to be worth their room, give them the best real model you have.

> [!CAUTION] Each step is a request to your provider. Max on Big-Chungus may take 300 of them for one question.

> [!SEE] jsagents:loading_models, jsagents:providers
