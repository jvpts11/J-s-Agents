# Code style

J's Agents is written as the J's Tech Series is, and its
[code style](https://github.com/jvpts11/js-tech-series/blob/main/docs/CODE_STYLE.md) is this repository's too. What
follows is what this mod adds to it.

- **The header** of every source names this mod: `This file is part of J's Agents.` `checkLicenceHeaders` holds it.
- **Only the public API** of J's Core and J's Computers is used in `src/main`. `PromisedApiTest` fails on any other name
  of theirs. When something is missing, it is asked for there, not reached around here. The tests may use anything.
- **The logic is apart from the game.** The packages `act`, `book`, `model`, `provider`, `run`, `talk` and `text` name
  no class of the game and are covered by unit tests; `client`, `content`, `net` and `server` bind them to it and are
  covered by the tests in the game.
- **Nothing blocks the game.** A provider is asked on a virtual thread, and what it says is brought to the game's own
  thread before it touches anything of the game's.
- **A key goes nowhere but to its provider**: not into a log, an error, a packet or the text of a failure. A test that
  handles a failure checks that.
- **No test asks a real provider.** `FakeProvider` is a server on the machine's own address that says what a test tells
  it to, in either form.
- **Every sentence** a player reads is a `TextKey`, with its Portuguese in `lang/pt_br.json`; `TranslationsTest` keeps
  the two together. What a model is told is in English and is no text key.
- **The book** is Markdown under `assets/jsagents/jstech/manuals/handbook`, a folder for each language, both with the
  same pages.
