---
section: machines
order: 20
icon: jsc:ai_server
---
# Loading a model

An agent answers on any computer of a network that has one of its models loaded on some machine. The machine can be the very desk you sit at or an AI Server three rooms away.

## How to load one

1. Put the stick or the disk in a computer of the network and copy the model's file, which ends in `.mdl`, to a disk of the machine that will run it.
2. Install an inference service there, such as vServe, or an AI framework ([](jsc:ai_frameworks)).
3. Open the Neural Manager, pick the model and press Load ([](jsc:neural_manager)).

Its weights go into the video memory of the machine's cards, and into its system memory when they do not fit, which is slower. The context window takes what is left: a model found with one of 200K tokens may load on a desk with 16K of it. Orion shows how much it has.

## How many at once

A conversation holds some of its machine's tokens per tick while it is being answered: one for each million of the model's parameters, so 8,000 for Ode and four million for Big-Chungus. When the machine has none left the next question waits, whoever asked first going first. More cards, or the same model on a second machine, serve more people.

## If something goes wrong

> [!PROBLEM] The agent has nowhere to think.
> No machine of this computer's network has the model loaded. Load it, or pick another at the top of the window.

> [!PROBLEM] The agent lost its machine.
> The machine went off, or somebody unloaded the model midway. Load it again and ask once more.

> [!PROBLEM] It is waiting for a machine with room.
> Others are being answered. The window says how many are before you.

> [!SEE] jsagents:finding_models, jsagents:trying_harder
