<p align="center"><img src="docs/brand/agents.png" alt="J's Agents" width="720"></p>

# J's Agents

An add-on of [J's Computers](https://github.com/jvpts11/js-tech-series) for Minecraft 1.21.1 on NeoForge that puts
three AI agents inside the game's computers. They chat, write and build programs, run commands and draw pictures, on
the in-game computers and nowhere else. It is entirely unnecessary, and it works.

- **Brent**, by Neurotic: the careful one. Chats, keeps projects, and in the terminal, as **Brent Code**, plans
  before it does and sends helpers.
- **GFT**, by ClosedAI: the cheerful one. Makes pictures for Paint and for the wallpaper, and in the terminal, as
  **tome**, does the one thing it is told.
- **Orion**, by Doodle: the one that sees. Looks at the in-game screen when you share it, takes in the most at once,
  and in the terminal is **Orion-CLI**.

Leave one **at work** on a computer and it goes on without you: it looks at the stock, sends what is over to another
network, asks other agents for their part, on that computer, on another, or on somebody else's network. You see all it
may do before you say yes, and it can do nothing else.

## What it needs, in the game and out of it

**In the game**, an agent needs a model. There are fourteen, left behind in the abandoned datacenters, from Ode, which
runs on a desk, to GFT-6.9-Big-Chungus, which fills a rack of the Exa. Load one on a machine of your network and every
computer of the network has the agent. The machine's memory decides how much of a conversation it remembers, and its
tokens how many people it serves at once. A larger model can be made to try harder: more thought, more steps, more
helpers, and a second look at what it changed before it says it is done.

**Out of the game**, a real model answers, at a provider you choose: a service on the internet with a key of your own,
or a program on your own machine, such as Ollama or LM Studio. The mod ships no key, names no provider for you and is
off until you set one. See [docs/PROVIDERS.md](docs/PROVIDERS.md).

## What leaves the game

What you write to an agent, the in-game files it reads, what its in-game commands print, and a picture of the in-game
screen when you share it go to the provider you set, and to nobody else. Never your real files, your real screen or
your name. Before anything is sent for the first time, the game tells you so and waits for your yes.

Your key stays in a folder of your own on your machine, `.jsagents`, apart from the game's: no modpack takes it along,
and it is never sent to a server. The owner of a server may set keys of their own that answer for its players, who are
never sent them.

## What an agent may do

An agent asks before every change it makes and every command it runs, and shows the whole of what it would do. What it
reads can be written by other players, and some of them will try to talk to it, so the game never takes their words for
yours: whatever an agent is given is marked with who wrote it, leaves you gave are asked about again after a stranger's
words, letters that do not show are written out, and one left at work does no more for a stranger than look at the
stock. None of that makes a model wise, so the question is still worth reading.

## Installing

Put these in `mods/`, on NeoForge 21.1.x for Minecraft 1.21.1:

- J's Agents
- J's Computers, of the 0.7 line
- J's Core, at the same version as J's Computers

On a server, both the server and the players need the mod. Builds are on CurseForge.

## Building from source

The mods it stands on are on no public Maven yet, so they are built first, at the commit `gradle.properties` names:

```
git clone https://github.com/jvpts11/js-tech-series.git
cd js-tech-series
git checkout <jstech_commit>
./gradlew :core:publishToMavenLocal :computers:publishToMavenLocal :testkit:publishToMavenLocal \
    :gradle-plugin:publishToMavenLocal -Prelease
```

and then this one, with Java 21:

```
./gradlew build                 # the jar and the unit tests
./gradlew runClient             # the game, with the mod in it
./gradlew runGameTestServer     # the tests in a real server
./gradlew runClientTests        # the tests in a real window
```

The mod uses only the public API of J's Core and J's Computers, and a unit test holds it to that, so it also reads as
an example of a large add-on. No test ever asks a real provider: a recorded one answers them.

## Contributing

Read the [code style](docs/CODE_STYLE.md) and the [AI contribution policy](AI_POLICY.md) first. Every asset is
accounted for in the [asset registry](ASSET_REGISTRY.md).

## Licence

[LGPL-3.0-only](COPYING.LESSER), which builds on the [GPL-3.0](COPYING). J's Agents is a parody: its houses, agents and
models are characters of the game, and it is not affiliated with or endorsed by any maker of real ones.
