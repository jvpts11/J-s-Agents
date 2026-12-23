# Changelog

All notable changes to J's Agents are recorded here, newest first. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versions are numbered as the
[J's Tech Series](https://github.com/jvpts11/js-tech-series/blob/main/docs/RELEASING.md) numbers its own.

## [Unreleased]

### Added
- Three agents for the computers of J's Computers, each with a window for the desktop and a program for the terminal:
  Brent and Brent Code, by Neurotic; GFT and tome, by ClosedAI; Orion and Orion-CLI, by Doodle.
- Fourteen models for them, from Orion-nano to GFT-6.9-Big-Chungus, left on sticks and disks in the abandoned
  datacenters. A model loads on a machine of the network, with as much of its context window as the machine has memory
  for, and serves every computer of the network as long as the machine has tokens left.
- Providers: a real model of your choice answers for each of them, over Anthropic's or OpenAI's format, from a service
  on the internet or a program on your own machine. A screen sets them up and tests them. Nothing is sent before you are
  told what leaves the game and say yes.
- A server may answer with keys of its own for the players who have none. They are never sent the keys, and each asks 30
  questions an hour unless the server's owner says otherwise.
- Agents list, read, search, write and delete the files of the in-game computer and run its commands. They ask before
  every change and every command, and show what they would change.
- Conversations and projects, kept as files on the in-game computer's own disk.
- GFT makes pictures, for the Pictures folder, for Paint and for the wallpaper.
- Orion sees the in-game screen when it is shared.
- Brent Code has a plan mode, in which nothing changes until the plan is accepted, and helpers that work side by side.
- Effort, from Low to Max: how much an agent thinks and how many steps it takes over a question, picked in the window or
  with `/effort`. A larger model can be made to try harder, leads more helpers, reads more at once and, from High on, has
  what it changed looked over before it says it is done.
- Agents left at work: one stays on a computer with a job of its own, wakes by the clock or for a letter, and may do only
  what its player said yes to. They are listed, paused, woken and taken off under At work, or with `/agents`.
- Agents ask one another for things: on the same computer, on another of the network, and across federated networks.
- A server's owner sets the hardest an agent tries with the server's keys, and how often one at work may wake.
- Frames 12's Autopilot answers what it has no command for with a model within reach.
- A book, Human in the Loop, Mostly to Press Enter.
- Everything in English and in Brazilian Portuguese.
