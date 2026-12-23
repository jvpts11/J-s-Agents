---
section: first
order: 20
icon: jsc:standard_access_point
---
# Setting a provider up

Each model of the agents can have a provider of its own, or one can answer for all the models of an agent. Which real model stands behind Ode or Legend is your choice; the game never says and never picks one for you.

## The screen

Open it from any agent's window, at the bottom left, with `/providers` in a terminal, or from the Mods list of the game.

1. Pick the agent on the left and the model beside it.
2. Pick the form your provider speaks: Anthropic's or OpenAI's. Most providers and nearly every program for your own machine speak OpenAI's.
3. Write its address and your key. A program on your own machine has no key: leave it empty.
4. Write the model's name exactly as your provider writes it.
5. Press Test. It asks one short question and says how long the answer took.

Table: Addresses that work

| Where it runs | Address |
| --- | --- |
| Anthropic | `https://api.anthropic.com` |
| OpenAI | `https://api.openai.com` |
| DeepSeek | `https://api.deepseek.com` |
| Ollama, on your machine | `http://localhost:11434` |
| LM Studio, on your machine | `http://localhost:1234` |

GFT has one field more, For pictures: the name of your provider's model of images. Leave it empty and GFT draws by itself, in pixels, which costs less and has more character.

> [!CAUTION] A provider on the internet charges for every answer, and an agent that works answers many times for one question. Set a limit on your account there before you let one loose on a large project.

## Where your key is

In the file `config/jsagents-client.toml` of your game, and nowhere else. It is never sent to a server. Give that file to nobody, and take it out before you share your game's folder.

## If something goes wrong

> [!PROBLEM] The key was refused.
> It is wrong, or of another provider. Copy it again, whole.

> [!PROBLEM] No such model, or nothing there.
> The model's name is not as your provider writes it, or the address has a part too many. An address ends where the examples do.

> [!PROBLEM] Nobody answers there.
> The program on your own machine is not running, or it listens at another number.

> [!SEE] jsagents:what_leaves, jsagents:server_keys
