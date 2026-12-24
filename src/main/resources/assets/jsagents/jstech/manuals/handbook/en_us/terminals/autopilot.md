---
section: terminals
order: 40
icon: jsc:exa_personal_computer
---
# Autopilot, with something to say

Autopilot is the assistant in the taskbar of Frames 12 ([](jsc:frames_12)). By itself it changes settings, tidies files and opens programs, and asked anything else it only says what it can do. With J's Agents installed and one of its models within reach, that model answers the rest in Autopilot's pane, and the head of the pane says which.

There is nothing to turn on. It takes what any agent takes, a model loaded on a machine of the network and a provider that answers for it ([](jsagents:loading_models), [](jsagents:providers)), besides what Autopilot itself asks for: Frames 12, and a processor whose neural processor gives 40 TOPS or more.

It answers in a few sentences and does nothing on the computer: for that, open the agent's own program. Each question stands alone, so it does not remember the one before.

Which model answers is the smallest within reach, or the one named under `autopilot` in `config/jsagents-client.toml`, by its short name, as `autopilot = "ode"`; written `"off"`, none does, and Autopilot is as it was.

> [!NOTE] What you ask it then goes to your provider, as what you ask any agent does. What Autopilot does by itself never leaves the game.

> [!SEE] jsagents:chatting, jsagents:finding_models
