---
section: machines
order: 20
icon: jsc:ai_server
---
# Loading a model

A model on a disk only takes up room. Loaded, it sits in the memory of a machine, and from then on every computer of that network has the agent. The machine can be the very desk you sit at or an AI Server three rooms away.

## How to load one

1. Put the stick in a Dock Station ([](jsc:dock_station)), or the disk in a disk slot of a computer of the network, and copy the model's file, which ends in `.mdl`, to a disk of the machine that will run it.
2. Install on that machine an inference service, such as vServe, or an AI framework ([](jsc:ai_frameworks)). For its graphics cards to do the work, it needs a framework of the Standard on, or OpenCompute beside the service: with the service alone, the processors do it, and slowly.
3. Open the Neural Manager, pick the model and press Load, then the machine ([](jsc:neural_manager)).

It worked when the light at the bottom left of the agent's window turns green, with the machine's name beside it.

Its weights go into the video memory of the machine's cards, and into its system memory when they do not fit, which is ten times slower. The context window takes what is left: a model found with one of 200K tokens may load on a desk with 16K of it, and forget sooner what was said. The bar at the top right of Brent's and Orion's windows shows how much it has.

On the cards beside the weights stands every conversation the model is having, and each takes more room the longer it gets. A conversation left alone while others are answered may be put in system memory, and is there again when you go on with it. [](jsc:models_on_the_cards) tells how a machine shares its cards out, and the Neural Manager shows it.

## Models of another network

A model loaded on a federated network answers on yours too, once that network lets yours call it ([](jsc:wan_gateways)). `/model` and the list at the top of a window say whose machine it is: "Legend, served by legend-1 (AI Network)". Your own network's machines are taken first.

## How many at once

A conversation holds some of its machine's tokens per tick while it is being answered: one for each million of the model's parameters, so 8,000 for Ode and four million for Big-Chungus ([](jsagents:finding_models)). When the machine has none left the next question waits, whoever asked first going first. More cards, or the same model on a second machine, serve more people.

## If something goes wrong

> [!PROBLEM] The agent has nowhere to think.
> No machine of this computer's network has the model loaded. Load it, or pick another at the top of the window.

> [!PROBLEM] The agent lost its machine.
> The machine went off, or somebody unloaded the model midway. Load it again and ask once more.

> [!PROBLEM] It is waiting for a machine with room.
> Others are being answered. The window says how many are before you.

> [!PROBLEM] It says you are next, and your turn never comes.
> The machine is too slow for the model: it does not make, each tick, the tokens one answer holds. Put the cards to work with a framework, add cards until the weights fit in video memory, or load a smaller model.

> [!SEE] jsagents:finding_models, jsagents:trying_harder
