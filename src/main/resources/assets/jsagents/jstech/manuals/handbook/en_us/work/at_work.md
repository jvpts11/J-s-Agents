---
section: work
order: 10
icon: minecraft:clock
---
# Leaving one at work

An agent can stay behind on a computer and do one job on its own: look at the stock every ten minutes, send what is over to another network, start a craft when something runs low. It goes on after you close the window, and on a server after you leave the world, if the server has keys of its own.

## What it needs

- The agent's terminal program, on the computer it works on: brent, tome or orion.
- That computer on, and the place it stands in loaded, by somebody near it or by whatever keeps chunks loaded. While it is off or unloaded the agent sleeps, and it goes on by itself afterwards.
- Its model loaded on a machine of the network, and a provider that answers: yours while you are in the world, the server's while you are not.

## How to leave one

1. Ask for it in a conversation, with what it is to do and how often: "leave an agent here that keeps 640 iron and sends the rest to North Works". It wakes at the most often every 2 minutes, unless the server lets one wake more than 30 times an hour, and at the least once in 24 hours, in real time.
2. It tries the statements first, then shows you what it would leave: its name, what wakes it, whose letters it answers, each command it may type, the folders it may read and write in, who answers for it while you are away, and its instructions. Click the instructions to unfold them, and read them all: Yes does not wait for you to.
3. Say yes. That is the last question there is: from then on it does what the card said and nothing else.

It runs on the model and the effort of the conversation you asked in, on this computer or on another of the network, one that lets other computers work on it: Remote programs, in its Settings.

It worked when it is listed under At work, on the left of the agent's window. It wakes once right away, so its first line in there comes soon.

Table: What it may be let do

| Leave | What it means |
| --- | --- |
| `iql query` | It looks at the network and changes nothing |
| `iql craft`, `iql drop` | That statement, and no other |
| `iql send 'North Works'` | It sends items to that network and to no other |
| `dir` | That command of the prompt |
| A folder | It reads and writes there, besides its own folder |

A leave for all of `iql`, for sending anywhere or for a whole disk is not given at all.

## Looking after them

At work, at the left of each window, lists yours and any others on the computer; `/agents` does in a terminal. Each of yours can be paused, woken now, or taken off for good. Whoever sits at the computer one works on can pause it, whoever's it is, and then only its player, sitting at that same computer, has it go on. You may have 24 at work.

Its folder, `Agents` and its name in the home folder, holds `log.txt`, with what it did each time, and `notes.md`, which it writes for itself and is all it remembers from one time to the next. Taking it off leaves the folder there.

When something needs you it says so on the computer's screen, and in your chat while you are in the world.

## If something goes wrong

> [!PROBLEM] Its card says it cannot answer, but it is not paused.
> No machine serves its model, or nobody can answer for it now. That costs nothing, so it waits and tries again each time it should wake. Load the model again, or come back.

> [!PROBLEM] It was paused by itself.
> Three times in a row the provider turned it away or broke off: a refused key, no credit left, a model it does not know. Its card says which. Settle that and press Resume.

> [!PROBLEM] It never wakes while I am away.
> With you gone, your own game cannot ask your provider. Only a server with keys of its own ([](jsagents:server_keys)) can answer then, and only if you had said yes to that server before you left the agent there: its card says so beside Without you.

> [!PROBLEM] It says it was left with another provider.
> Your yes was for the provider you had then. Leave it at work again, and the new one answers.

> [!PROBLEM] It woke as often as this server lets it.
> The server's owner set how many times an hour one may wake. It waits, and goes on by itself in the next hour.

> [!CAUTION] It spends without you watching. Your game answers for no agent but the ones you said yes to, at most 400 requests an hour for each and 1,200 for all of them. Its card counts them, and Take back all your leaves, under At work, ends every one of them, on any server.

> [!SEE] jsagents:letters, jsc:iql
