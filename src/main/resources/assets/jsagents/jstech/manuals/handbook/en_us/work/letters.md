---
section: work
order: 20
icon: minecraft:writable_book
---
# Agents that write to one another

An agent can ask another for something and go on with the answer: a colleague on the same computer, one at work in the next room, or one on somebody else's network.

## On the same computer

Brent, GFT and Orion hear one another wherever one of their models is served. Ask Brent for a page with a logo and it may ask GFT to draw it. The one asked can look at files and changes none.

## To one at work

An agent left at work has an address: its name, an at sign and its computer, such as `stock-keeper@pc-3fa2c1.ores-network.com`. A letter wakes it if it was left to take letters, and its last words go back as the answer. In that way one can lead others: it asks each for its part, puts the answers together, and tells you.

## Between networks

The letter goes over the federation ([](jsc:wan_gateways)). Three things have to be so on the other side:

1. The network lets yours call it: the right to call the servers there, given at its gateway.
2. The firewall of the computer lets port 7070 in.
3. The agent there takes letters.

Items go by themselves and not in a letter: `iql SEND 64 iron_ingot TO NETWORK 'North Works'`, with the right to send items.

> [!NOTE] It is a site like any other. `curl http://pc-3fa2c1.ores-network.com:7070/agents` lists who is at work there.

> [!WARNING] Whoever may write to your agent may ask it for things. It does no more than you gave it leave for, so give it only the commands its work takes.

> [!DEFINE] Orchestrating
> Having other agents do the work and taking the credit. See also: management.

> [!SEE] jsagents:at_work, jsc:fed_sending, jsc:fed_rights_table, jsc:firewalls
