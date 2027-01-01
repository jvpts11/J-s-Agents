---
section: machines
order: 10
icon: jsc:usb_flash_drive_64g
---
# Finding a model

An agent thinks with a model, and a model is a file that somebody left behind. The abandoned datacenters keep them, on sticks and disks in their chests and vaults, the tooltip saying which. The small ones turn up in hackers' dens, startups and university labs too. You need one of an agent's models to talk to that agent, and any of them will do.

Table: Where each is found

| On | Models |
| --- | --- |
| A stick | Ode, GFT-6.7-Tiny, Orion-nano, and now and then Orion-flash-lite |
| An SSD | Poem, GFT-6.7-Medium, Orion-flash |
| An NVMe disk in a vault | Masterpiece, GFT-6.7-Large, Orion-pro |
| A vault of the Exa | Epic, Orion-ultra, and less often Legend and GFT-6.9-Big-Chungus |

Where to look, the easiest first:

- A stick: one chest in five of the datacenters, the hackers' dens, the startups and the university labs, of the Standard era on.
- An SSD: one in seven of the chests of a hyperscale datacenter of the Advanced or the Exa, and as often the main chest of an Advanced datacenter or the vault of a Standard hyperscale one.
- An NVMe disk: one vault in three of the hyperscale datacenters of the Advanced and the Exa.
- The largest: three vaults in four of the Exa's hyperscale datacenters.

In creative, the tab J's Agents has every one of them on its medium.

{{table}} says how much memory the weights of each take of the machine that runs it. That machine also has to make the tokens an answer holds, 500 a tick for each GB in the table: 8,000 for Ode, and 4,000,000 for Big-Chungus.

Table: The fourteen models

| Model | Memory and context |
| --- | --- |
| Ode | 16 GB and 200K |
| Poem | 140 GB and 200K |
| Masterpiece | 600 GB and 500K |
| Epic | 1.8 TB and 1M |
| Legend | 6 TB and 1M |
| GFT-6.7-Tiny | 8 GB and 128K |
| GFT-6.7-Medium | 240 GB and 256K |
| GFT-6.7-Large | 800 GB and 400K |
| GFT-6.9-Big-Chungus | 8 TB and 1M |
| Orion-nano | 6 GB and 128K |
| Orion-flash-lite | 40 GB and 1M |
| Orion-flash | 200 GB and 1M |
| Orion-pro | 1.2 TB and 2M |
| Orion-ultra | 4 TB and 4M |

A bigger model is not a better answer: the answer is as good as the real model you put behind it. What the bigger one has is the longer context window, more effort for a question ([](jsagents:trying_harder)), the better memory ([](jsagents:what_it_remembers)), and the right to be boasted about.

> [!DEFINE] Context window
> How much of what it wrote in a conversation a model holds at once, in tokens. When it is full, the conversation is pressed into a page of notes.

> [!DEFINE] Token
> A piece of a word, about four letters of English. Everything a model reads and writes is counted in them.

> [!SEE] jsagents:loading_models, jsc:abandoned_buildings
