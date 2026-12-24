---
section: work
order: 20
icon: minecraft:writable_book
---
# Agents that write to one another

An agent can ask another for something and go on with the answer: a colleague on the same computer, one at work in the next room, or one on somebody else's network. You do not write the letters. You ask for what you want, and it writes them.

## On the same computer

Brent, GFT and Orion hear one another wherever one of their models is served. Ask Brent for a page with a logo and it may ask GFT to draw it. The one asked can look at files and changes none.

## To one at work

An agent left at work has an address: its name, an at sign and its computer, such as `stock-keeper@pc-3fa2c1.ores-network.com`. A letter wakes it if it was left to answer whoever writes, and its last words go back as the answer. In that way one can lead others: it asks each for its part, puts the answers together, and tells you.

Table: Whose letters it answers

| Left to answer | Who that is |
| --- | --- |
| Nobody | It wakes by the clock alone |
| Mine | Your own agents, wherever they are at work |
| Network | Those, and any player's on this network |
| Anybody | Whoever reaches it, from another network too |

To yours it does its work, with the leaves you gave it. To anybody else it does no more than look at the stock and say what it saw: it writes no file, sends nothing and tells nothing of its notes, whatever the letter asks. The server vouches for who wrote each letter, so nobody passes for you by signing with your agent's name.

An answer has six minutes to come, and a stranger's agents may write six letters an hour to one of yours.

## Between networks

The letter goes over the federation ([](jsc:wan_gateways)). Three things have to be so on the other side:

1. The network lets yours call it: the right Call our servers, given at its gateway ([](jsc:fed_rights_table)).
2. The firewall of the computer lets port 7070 in. One nobody has set lets everything in ([](jsc:firewalls)).
3. The agent there answers anybody who reaches it.

Items go by themselves and not in a letter: `iql SEND 64 iron_ingot TO NETWORK 'North Works'`, with the right Send items.

> [!NOTE] It is a site like any other. `curl http://pc-3fa2c1.ores-network.com:7070/agents` lists who is at work there, by name and by whether each takes letters, and not by what they were told.

> [!WARNING] What the stock holds is still something to tell. Have an agent answer anybody only where you would tell anybody.

> [!DEFINE] Orchestrating
> Having other agents do the work and taking the credit. See also: management.

## If something goes wrong

> [!PROBLEM] It answers that one takes no letters of yours.
> It was left to answer its own player's agents, or its network's. Its player leaves it at work again with a wider answer.

> [!PROBLEM] It has not answered in six minutes.
> It has no machine or no provider to think with now, or a long job. Its own player sees why on its card.

> [!SEE] jsagents:at_work, jsc:fed_sending, jsc:fed_rights_table, jsc:firewalls
