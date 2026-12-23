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

An address on the internet should be `https`: over plain `http` your key and all you ask can be read on the way, and the
screen warns you of it. Plain `http` is fine for your own machine and your own network.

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
whole conversation so far: up to 20 steps for one question of the smallest in-game models, and up to 300 for the largest
at their hardest. An agent left at work asks again each time it wakes. Set a limit on your account before you let one
loose.

### Effort

The effort a player picks in the game goes to the provider too, as `output_config.effort` in Anthropic's form and
`reasoning_effort` in OpenAI's: `low`, `medium`, `high`, `xhigh` or `max`. A provider that does not know one of them says
so, and is asked again with the nearest it takes, or with none; the mod remembers which until the game is closed.

## The files

`config/jsagents-client.toml` is the player's, `config/jsagents-server.toml` a server's. The mod writes both with their
comments the first time it runs. They hold keys: give them to nobody, and leave them out of a modpack you share.

```toml
accepted = true
autopilot = ""

[brent]
same_for_all = true
format = "anthropic"
url = "https://api.anthropic.com"
key = "..."
model = "the-name-your-provider-uses"

[orion.orion_nano]
format = "openai"
url = "http://localhost:11434"
key = ""
model = "the-name-your-program-uses"
```

- `accepted`: whether the player read what leaves the game and said yes. While it is false nothing is sent.
- `autopilot`: the model that answers in Frames 12's Autopilot, by its id (`ode`, `orion_nano`); empty for the smallest
  within reach.

## On a server

A server's own providers answer for the players who set none. What they ask goes through the server, which holds the key
and tells the players nothing of it, not even in an error.

- `questions_an_hour`: how many questions each player asks with the server's keys, 30 unless changed, 0 for none. The
  steps of one question do not count apart, up to 60 of them; past that it counts as one more.
- `most_effort`: the hardest an agent tries with the server's keys, `high` unless changed.
- `wakes_an_hour`: how many times an hour each agent left at work may wake, 30 unless changed. With 0 nobody leaves one.
- `/jsagents reload`, for operators of level 3, reads the file again.

A server without the file filled in sends nothing anywhere: each player's own provider is asked from their own machine.

An agent left at work is answered by the provider of the player who left it while they are in the world, from their own
machine, and by the server's otherwise. A player's machine answers only for the agents that player said yes to on it,
which it keeps in `config/jsagents-deployed.txt`, and for at most 400 requests an hour of each.

## What is sent

Each request holds what the agent is told of itself and of where it works (the in-game computer's name, its system, the
folder), its tools, and the conversation: what the player wrote, the in-game files it read, what its in-game commands
printed and, when the player shares the in-game screen, a picture of it. Nothing says who the player is, and nothing of
the real machine is in it. The request names its sender as `Minecraft mod`.
