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
  told what leaves the game and to whom, and say yes; a new address is asked about again.
- Your keys stay in a folder of your own, apart from the game's, each for the address it was typed for: no modpack and
  no server gets them.
- A server may answer with keys of its own for the players who have none. They are never sent the keys. Its owner sets
  how many questions and how many tokens an hour each takes, and `/jsagents asked` lists who asked how much.
- Agents list, read, search, write and delete the files of the in-game computer and run its commands. They ask before
  every change and every command, and show the whole of what they would do. They look things up in the game's manuals
  too.
- Four ways of working, changed with Shift+Tab, with `/mode` or under the box of a window: asking first, changing files
  freely, planning, and going on by itself until the work is done, asking about nothing. A server's owner may forbid
  the last.
- Goals: `/goal` and what is to be so has an agent work at it in rounds. It says first how one can tell that it is
  reached, another agent looks at each of those checks after every round, and it goes on until all of them hold or
  says why they cannot.
- What you say while an agent works waits its turn: it reads it between two steps.
- An agent takes as many steps as its work needs. An answer longer than the provider writes at once goes on by itself,
  and one that goes round in circles is stopped.
- A conversation that fills its context window is compacted: the agent goes on from your own words and its notes on
  the rest. It gets a little duller each time, the smaller models sooner, until `/clear`. Only what the agent itself
  writes fills the window.
- Every conversation takes its room on the cards of the machine that answers, more as it grows, and models of a
  federated network that lets yours call them answer here too.
- What other players wrote is never taken for your words: whatever an agent reads is marked with who wrote it, its
  question names what it has read, leaves you gave are asked about again after a stranger's words, and letters that do
  not show are written out.
- Conversations and projects, kept as files on the in-game computer's own disk.
- GFT makes pictures, for the Pictures folder, for Paint and for the wallpaper.
- Orion sees the in-game screen when it is shared.
- Brent Code has a plan mode, in which nothing changes until the plan is accepted, and helpers that work side by side.
  What it writes is seen line by line as it writes it.
- The terminal commands take options: `-c` goes on with the folder's last conversation, `-r` picks one, `-p` prints an
  answer and goes, and `--plan`, `--edits`, `--auto`, `--goal` and `--effort` say how it is to work.
- Effort, from Low to Max: how much an agent thinks over a question, picked in the window or with `/effort`. A larger
  model can be made to try harder, leads more helpers, reads more at once and, from High on, has what it changed looked
  over before it says it is done.
- Agents left at work: one stays on a computer with a job of its own, wakes by the clock or for a letter, and may do only
  what its player said yes to. They are listed, paused, woken and taken off under At work, or with `/agents`; whoever
  sits at the computer one works on can pause it, and a server's operators see and stop any with `/jsagents duties`.
- Agents ask one another for things: on the same computer, on another of the network, and across federated networks. One
  at work answers its own player's agents, the network's or anybody's, as it was left, and to a stranger it only tells
  what the stock shows.
- A server's owner sets the hardest an agent tries with the server's keys, how many steps one question may take, and how
  often one at work may wake.
- Frames 12's Autopilot answers what it has no command for with a model within reach.
- A book, Human in the Loop, Mostly to Press Enter.
- Everything in English and in Brazilian Portuguese.
