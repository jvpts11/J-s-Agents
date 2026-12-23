---
section: owners
order: 10
icon: jsc:server_rack
---
# Keys for a whole server

The owner of a server may have it answer for every player who has no provider of their own.

## How to set it up

1. Start the server once: it writes `config/jsagents-server.toml`.
2. Fill in a provider for each model, or one for all of an agent's, as the comments in the file say.
3. Start the server again, or type `/jsagents reload`.

What a player asks then goes through the server to that provider. No player is ever sent a key, and an error says only what kind it was. A player with a provider of their own for a model uses theirs, and the server hears nothing of it.

## The limit

Each player may ask 30 questions an hour with the server's keys, however many steps the agent takes over each. The line `questions_an_hour` changes it, and 0 turns it off for everybody. Players see what they have left under This server, on the providers' screen.

> [!CAUTION] What players ask with your key is asked in your name, and paid by you. The file with the key belongs to the server's machine alone.

A question of more than 60 steps counts as one more for each 60 it goes on.

## Effort, and agents at work

- `most_effort`: the hardest an agent tries with your keys, whatever its player picked. High unless changed.
- `wakes_an_hour`: how many times an hour each agent left at work may wake. 30 unless changed, and 0 lets nobody leave one. They ask with your keys while their player is away.

GFT draws by itself for those players: the server's keys make no pictures.
