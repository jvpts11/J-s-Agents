---
section: owners
order: 10
icon: jsc:server_rack
---
# Keys for a whole server

The owner of a server may have it answer for every player who has no provider of their own, with a key the owner pays for. Nobody has to: without one, each player's own provider answers from the player's own machine, and the server sends nothing anywhere.

## How to set it up

1. Start the server once: it writes `config/jsagents-server.toml`.
2. Fill in a provider for each model, or one for all of an agent's, as the comments in the file say.
3. Start the server again, or type `/jsagents reload`. It says how many models the server now answers for, and what is wrong in the file, if anything is.

What a player asks then goes through the server to that provider. No player is ever sent a key, and an error says only what kind it was. A player with a provider of their own for a model uses theirs, and the server hears nothing of it.

The `/jsagents` commands are for operators of level 3 and up, and for the server's console.

## The limit

Each player may ask 30 questions an hour with the server's keys, however many steps the agent takes over each. The line `questions_an_hour` changes it, and 0 turns it off for everybody. Players see what they have left under This server, on the providers' screen.

Questions differ a great deal in size, so what bounds your bill is counted in tokens, what is sent and what is answered together:

- `tokens_an_hour`: what one player's questions may take, three million unless changed, and 0 for no limit.
- `all_tokens_an_hour`: the same for all the players together. 0 unless changed, which is no limit.

`/jsagents asked` lists who asked how much this hour.

> [!CAUTION] What players ask with your key is asked in your name, and paid by you. The file with the key belongs to the server's machine alone. Instead of the key it can name a variable of that machine's environment, one that begins with `JSAGENTS_`: `key = "env:JSAGENTS_KEY"`.

A question of more than 60 steps counts as one more for each 60 it goes on.

## Effort, and agents at work

- `most_effort`: the hardest an agent tries with your keys, whatever its player picked. High unless changed.
- `most_steps`: how many times one question may ask your provider before it has to end. 0 unless changed, which is as often as the work takes.
- `auto_mode`: whether players may have an agent go on by itself here, whoever's keys answer ([](jsagents:ways_of_working)). True unless changed; with false a goal is still worked at, asking on the way.
- `wakes_an_hour`: how many times an hour each agent left at work may wake, whoever's keys answer for it. 30 unless changed, and 0 lets nobody leave one. They ask with your keys while their player is away, where the player agreed to that.
- `/jsagents duties` lists the agents at work, and with `pause` or `retire` and a name, an address or a player holds them off or takes them off.

GFT draws by itself for those players: the server's keys make no pictures.

> [!SEE] jsagents:providers, jsagents:at_work
