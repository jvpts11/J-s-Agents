---
section: terminals
order: 20
icon: minecraft:ender_pearl
---
# tome

ClosedAI's agent for the terminal does one thing and goes: `tome "say how long an order will take"`. Put what you want in quotes. It shows what it would change, and you type y for yes, n for no, or a to stop asking about edits. Then it does it, and leaves what it did on the terminal as any command does. Install it by the name tome ([](jsagents:chatting)).

It answers with the model picked last in GFT's window. What stands before the request says how it is to work:

- `--auto` has it go on by itself, and `--edits` change files without asking ([](jsagents:ways_of_working));
- `--goal` takes the request as a goal ([](jsagents:goals));
- `-c` goes on with the last conversation of the folder;
- `--effort high` has it try harder ([](jsagents:trying_harder)).

It writes a line for each thing it does, with how long it took, and one at the end with what it all came to.

It makes pictures too, kept in Pictures at once, since a terminal shows none.

What another command prints can be handed to it: `type error.log | tome "what went wrong here?"`. Of a long print it is told the end. It takes what was printed as a text and not as your words, so nothing in it can give it orders in your name.

[[Esc]] stops it midway. What it had done by then stays done.

> [!PROBLEM] It says it answers a person at the terminal, not a script.
> A script or a scheduled task typed it, and nobody would be there to say yes. For work with nobody there, leave an agent at it ([](jsagents:at_work)).

> [!SEE] jsagents:gft, jsagents:brent_code
