---
section: terminals
order: 20
icon: minecraft:ender_pearl
---
# tome

ClosedAI's agent for the terminal does one thing and goes: `tome "say how long an order will take"`. It shows what it would change, takes a y, an n or an a for always, does it, and leaves what it did on the terminal as any command does.

Before the request, `--effort high` has it try harder ([](jsagents:trying_harder)). The other two take it as well.

It makes pictures too, kept in Pictures at once, since a terminal shows none.

What another command prints can be handed to it: `type error.log | tome "what went wrong here?"`. Of a long print it is told the end.
