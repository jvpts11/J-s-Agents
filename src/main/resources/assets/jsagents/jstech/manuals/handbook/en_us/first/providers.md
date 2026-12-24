---
section: first
order: 20
icon: jsc:standard_access_point
---
# Setting a provider up

A provider is who really answers when an agent of the game does, so without one no agent says anything. Each model of the agents can have a provider of its own, or one can answer for all the models of an agent. Which real model stands behind Ode or Legend is your choice; the game never says and never picks one for you.

## Which kind to pick

- A service on the internet: you open an account there, make a key, and pay for what is asked. It answers fast and well, whatever your machine is.
- A program on your own machine, such as Ollama or LM Studio, with a model you download into it. It costs nothing and nothing leaves the machine, but the model takes memory of your graphics card, and the game wants some of it too.

Either way the real model has to be able to call tools, which is how an agent reads a file or runs a command. Most large ones can, and many small ones cannot. For Orion to see the screen, it has to take pictures too.

## The screen

Open it from any agent's window, at the bottom left, with `/providers` in a terminal, or from the Mods list of the game, with the Config button of J's Agents.

1. Pick the agent on the left and the model beside it.
2. Pick the format your provider speaks: Anthropic's or OpenAI's. Most providers and nearly every program for your own machine speak OpenAI's.
3. Write its address in Base URL, and your key. A program on your own machine has no key: leave it empty.
4. Write the real model's name exactly as your provider writes it.
5. Press Test. It asks one short question, and Answered in so many seconds means the agent can go to work.
6. Tick Same provider for all of Brent, or of whichever agent it is, if this one is to answer for its other models too. Then press Done.

Table: Addresses that work

| Where it runs | Address |
| --- | --- |
| Anthropic | `https://api.anthropic.com` |
| OpenAI | `https://api.openai.com` |
| DeepSeek | `https://api.deepseek.com` |
| Ollama, on your machine | `http://localhost:11434` |
| LM Studio, on your machine | `http://localhost:1234` |

GFT has one field more with OpenAI's format, For pictures: the name of your provider's model of images. Leave it empty and GFT draws by itself, in pixels, which costs less and has more character.

> [!CAUTION] A provider on the internet charges for every answer, and an agent that works answers many times for one question. Set a limit on your account there before you let one loose on a large project.

An address on the internet has to begin with `https`. To a plain `http` one the game never sends a key, since anybody on the way could read it. Plain `http` is fine for your own machine and your own network at home.

A program on your own machine also decides how much of a conversation its model holds. Give it 16,384 tokens or more: with less, it forgets what the agent was told of its tools.

## Where your key is

In a folder of your own on your machine, `.jsagents`, in the file `keys.toml`, and nowhere else. It is not in the game's folder, so no modpack you make or send takes it along, and it is never sent to a server. A key is used for the address you typed it for and for no other.

Which address and which model answer are in `config/jsagents-client.toml`, without the key. A modpack may bring that file with an address of its own: the game tells you where your words would go, and waits for your yes, before it asks anybody new.

## If something goes wrong

> [!PROBLEM] The key was refused.
> It is wrong, or of another provider. Copy it again, whole.

> [!PROBLEM] No such model, or nothing there.
> The model's name is not as your provider writes it, or the address has a part too many. An address ends where the examples do.

> [!PROBLEM] Nobody answers there.
> The program on your own machine is not running, or it listens at another number.

> [!PROBLEM] It answers, but takes no tools.
> That real model can only talk. Pick another one that can call tools, at the same provider if it has any.

> [!PROBLEM] No credit left.
> The account has no money in it, or it reached the limit you set there.

> [!SEE] jsagents:what_leaves, jsagents:server_keys
