---
section: windows
order: 17
icon: minecraft:target
---
# Giving it a goal

A question ends when the agent has answered it. A goal ends when it is true. Say what you want to be so, and the agent goes at it round after round until it is, or until it can tell you why it cannot be.

1. Type `/goal` and what you want, in a terminal or in the box of a window: `/goal a page that lists every sale of the day, and opens at once`. In a window, Set a goal in the menu under the box writes the first word for you.
2. The agent first says how anybody could tell that it is reached: one to four checks. They stand over the conversation from then on.
3. It works. When it thinks it is done, another agent that did none of the work looks at each check, with a figure where there is one: `340 ms`.
4. While a check does not hold, there is another round. Once they all do, the goal is reached.

Put the figures in the goal yourself, since they become the checks. "A fast page" is a matter of taste, and "a page that answers in under 200 ms" is not.

While it works at a goal it goes on by itself, as in Auto ([](jsagents:ways_of_working)). Where the server forbids that, it asks as before, and a goal is worked at only while you are there to answer.

## Stopping, and going on

The goal is kept with its conversation while the agent works at it, so a game that closes in the middle loses no more than its last steps. Open the conversation again and it stands where it was.

[[Esc]] stops it and keeps the goal. Press [[Enter]] on an empty line, or pick Go on with the goal in a window's menu, and it goes on. Anything you write goes with it. `/goal clear` lets go of it, and `/goal` alone says how it stands.

It gives up by itself when nothing moved in the last rounds, or when it finds that what you want cannot be had here. The reason stands with the checks.

A finished round is folded into two lines: what was done, and what that changed. [[Ctrl]]+[[O]] shows all its steps.

> [!CAUTION] Each round is many requests to your provider, and the look at the checks is one more agent. The line over the checks counts what was written so far.

> [!SEE] jsagents:ways_of_working, jsagents:trying_harder
