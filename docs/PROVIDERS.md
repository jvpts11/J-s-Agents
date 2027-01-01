# Providers

A provider is whoever answers for a model of the agents: a company with a service on the internet, or a program on your
own machine. The mod speaks the two forms nearly all of them take, Anthropic's Messages API and OpenAI's Chat
Completions API, and chooses nothing for you.

## Setting one

In the game, open an agent's window and press the line at its bottom left, or type `/providers` in an agent's terminal,
or press Config beside J's Agents in the list of mods. For each model of an agent, or once for all of them:

| Field | What goes in it |
| --- | --- |
| Format | Anthropic or OpenAI: the form the provider speaks |
| Base URL | Its address, without the path of the request |
| Key | The key it gave you; empty for a program on your own machine |
| Real model | The model's name exactly as the provider writes it |
| For pictures | GFT alone, OpenAI's form alone: the provider's model of images. Empty, GFT draws by itself |

**Test** asks the provider one short question with what is on the screen and says how long the answer took.

### Addresses

| Provider | Format | Address |
| --- | --- | --- |
| Anthropic | Anthropic | `https://api.anthropic.com` |
| OpenAI | OpenAI | `https://api.openai.com` |
| DeepSeek | OpenAI, or Anthropic | `https://api.deepseek.com`, or `https://api.deepseek.com/anthropic` |
| Ollama | OpenAI | `http://localhost:11434` |
| LM Studio | OpenAI | `http://localhost:1234` |
| llama.cpp (`llama-server`) | OpenAI | `http://localhost:8080` |
| Any other that speaks one of the two | as it says | as it says |

The mod adds the path of the request by itself: `/v1/messages`, or `/v1/chat/completions`. An address that already has a
path keeps it, so `https://example.com/api/openai` is asked at `https://example.com/api/openai/chat/completions`.

An address on the internet has to be `https`: over plain `http` your key and all you ask could be read on the way, so
the key is never sent there. Plain `http` is fine for your own machine and your own network.

### Which model to pick

An agent works by asking for actions (reading a file, running a command) and reading what came of them, so the real
model has to be able to call tools. Most of the large ones can; many small ones for your own machine cannot, and answer
with words where an action was due. For Orion's screen it has to take pictures too.

A program on your own machine also decides how much of a conversation its model holds at once. Give it 16,384 tokens or
more: with less it forgets what the agent is told of its tools. In Ollama that is `OLLAMA_CONTEXT_LENGTH`, in llama.cpp
`--ctx-size`, which its `--parallel` divides among the conversations it answers at once.

These were tried with the agents in December 2026, on a repair of a program that did not build and on a drawing, and the
first of them on agents left at work too. Newer ones will do as well or better.

| Model | Where | How it did |
| --- | --- | --- |
| Qwen4 35B A3B, `UD-IQ3_XXS` | llama.cpp, about 21 GB of a graphics card's memory and 12 GB of the machine's | Left an agent at work from a plain request, led two others on another computer and another network, and did better the harder it was told to try |
| `deepseek-v4-pro` | DeepSeek | Did both; takes no pictures, so not for Orion's screen |
| `deepseek-flash` | DeepSeek | Did both, and sees the screen |
| `inkling-2-mini:26b-a5b-iq4_NL` | Ollama, about 19 GB of a graphics card's memory | Did both, and checked its work |
| `qwen3.5:9b` | Ollama, about 7 GB | Repaired the program three times out of three; what it draws is hard to make out |

Models differ a great deal in what they cost. An agent asks its model once for each step it takes, each time with the
whole conversation so far, and takes as many steps as the work needs: a question may be one request, and a program written
and mended hundreds. A goal is worked at in rounds of them, with one agent more to look at its checks after each. An agent
left at work asks again each time it wakes. Set a limit on your account before you let one loose.
### How long an answer is

Every answer is asked for with room for 65,536 tokens. A provider that lets less says so, and is asked again for half,
until it takes it; the mod remembers how much until the game is closed. An answer that ends at that limit is gone on with
by itself. Where the conversation is longer than the real model takes, it is pressed into the agent's notes and gone on
with from there, however much room the model has in the game.

### Effort

The effort a player picks in the game goes to the provider too, as `output_config.effort` in Anthropic's form and
`reasoning_effort` in OpenAI's: `low`, `medium`, `high`, `xhigh` or `max`. A provider that does not know one of them says
so, and is asked again with the nearest it takes, or with none; the mod remembers which until the game is closed.

## The files

The mod writes each of its files with its comments, the first time it is needed.

| File | What it holds |
| --- | --- |
| `config/jsagents-client.toml` | Who answers for each model, for a player. No keys |
| `.jsagents/keys.toml`, in the folder of the machine's user | The player's keys, and who they agreed to send their words to |
| `.jsagents/left_at_work.toml` | The agents at work the player's game answers for |
| `config/jsagents-server.toml` | A server's providers, with their keys, and its limits |

A player's keys are apart from the game's folder on purpose: a modpack, a backup sent for help or a folder shared with a
friend holds none. Each is kept for the address it was typed for and is given to no other, so settings that came with a
pack get no key, and the player is asked before their words go to an address they never agreed to. Only the user of the
machine may read the files, where its system can say so. A server's file is its owner's alone.

```toml
autopilot = ""

[brent]
same_for_all = true
format = "anthropic"
url = "https://api.anthropic.com"
model = "the-name-your-provider-uses"

[orion.orion_nano]
format = "openai"
url = "http://localhost:11434"
model = "the-name-your-program-uses"
```

- `autopilot`: the model that answers in Frames 12's Autopilot, by its id (`ode`, `orion_nano`); empty for the smallest
  within reach, `off` for none.

## On a server

A server's own providers answer for the players who set none. What they ask goes through the server, which holds the key
and tells the players nothing of it, not even in an error.

- `key`: in a server's file, beside each `url`. It may name a variable of the machine's environment instead, one that
  begins with `JSAGENTS_`: `key = "env:JSAGENTS_ANTHROPIC"`.
- `questions_an_hour`: how many questions each player asks with the server's keys, 30 unless changed, 0 for none. The
  steps of one question do not count apart, up to 60 of them; past that it counts as one more.
- `tokens_an_hour`: how many tokens one player's questions take in an hour, what is sent and what is answered together,
  three million unless changed, 0 for no limit. This is what bounds what a player costs.
- `all_tokens_an_hour`: the same for all the players together, 0 for no limit, which it is unless changed.
- `most_effort`: the hardest an agent tries with the server's keys, `high` unless changed.
- `most_steps`: how many times one question may ask your provider before it has to end, 0 unless changed, which is as
  often as the work takes.
- `auto_mode`: whether players may set an agent to go on by itself on this server, whoever's keys answer, `true` unless
  changed.
- `wakes_an_hour`: how many times an hour each agent left at work may wake, 30 unless changed. With 0 nobody leaves one.
- `/jsagents reload`, for operators of level 3, reads the file again. `/jsagents asked` lists who asked how much this
  hour, and `/jsagents duties` the agents left at work, with `pause` and `retire` for any of them.

A server without the file filled in sends nothing anywhere: each player's own provider is asked from their own machine.

An agent left at work is answered by the provider of the player who left it while they are in the world, from their own
machine, and by the server's otherwise, where the player agreed to that as they left it. A player's machine answers only
for the agents that player said yes to on it, with the provider they had then, and for at most 400 requests an hour of
each and 1,200 of all.

## What is sent

Each request holds what the agent is told of itself and of where it works (the in-game computer's name, its system, the
folder), its tools, and the conversation: what the player wrote, the in-game files it read, what its in-game commands
printed and, when the player shares the in-game screen, a picture of it. Nothing says who the player is, and nothing of
the real machine is in it, but a shared screen shows whatever is on it, a name too. The request names its sender as
`Minecraft mod`.

What others wrote is told apart from what the player said. A file, a page, a letter, what a command printed or what an
earlier conversation held goes to the provider between marks that name where it came from, which no text can close by
itself, and the model is told that what stands between them is something it was given and no order. That lowers what a
planted sentence can do; it is the player's yes, asked for by the game and never by the model, that decides what
happens.
