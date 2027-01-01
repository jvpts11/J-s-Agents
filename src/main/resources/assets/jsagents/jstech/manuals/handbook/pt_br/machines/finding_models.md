---
section: machines
order: 10
icon: jsc:usb_flash_drive_64g
---
# Achar um modelo

Um agente pensa com um modelo, e um modelo é um arquivo que alguém deixou para trás. Eles estão nos datacenters abandonados, em pen drives e discos dentro dos baús e dos cofres, e passando o mouse no item você vê qual é. Os pequenos também aparecem em covis de hacker, startups e laboratórios universitários. Para falar com um agente você precisa de um dos modelos dele, e qualquer um serve.

Table: Onde se acha cada um

| Em | Modelos |
| --- | --- |
| Um pen drive | Ode, GFT-6.7-Tiny, Orion-nano e, de vez em quando, Orion-flash-lite |
| Um SSD | Poem, GFT-6.7-Medium, Orion-flash |
| Um disco NVMe num cofre | Masterpiece, GFT-6.7-Large, Orion-pro |
| Um cofre da Exa | Epic, Orion-ultra e, mais raros, Legend e GFT-6.9-Big-Chungus |

Onde procurar, começando pelos mais fáceis:

- Pen drive: um baú em cada cinco dos datacenters, covis de hacker, startups e laboratórios universitários, da Standard em diante.
- SSD: um baú em cada sete dos datacenters de hiperescala da Advanced e da Exa. Com a mesma chance, o baú principal de um datacenter comum da Advanced, ou o cofre de um de hiperescala da Standard.
- Disco NVMe: um cofre em cada três dos datacenters de hiperescala da Advanced e da Exa.
- Os maiores: três cofres em cada quatro dos datacenters de hiperescala da Exa.

No criativo, a aba J's Agents tem todos eles, cada um na sua mídia.

A {{table}} mostra quanta memória os pesos de cada um ocupam na máquina que vai rodar ele. Essa máquina também precisa fazer os tokens que uma resposta segura, que são 500 por tick para cada GB da tabela: 8.000 para o Ode, e 4.000.000 para o Big-Chungus.

Table: Os catorze modelos

| Modelo | Memória e contexto |
| --- | --- |
| Ode | 16 GB e 200K |
| Poem | 140 GB e 200K |
| Masterpiece | 600 GB e 500K |
| Epic | 1,8 TB e 1M |
| Legend | 6 TB e 1M |
| GFT-6.7-Tiny | 8 GB e 128K |
| GFT-6.7-Medium | 240 GB e 256K |
| GFT-6.7-Large | 800 GB e 400K |
| GFT-6.9-Big-Chungus | 8 TB e 1M |
| Orion-nano | 6 GB e 128K |
| Orion-flash-lite | 40 GB e 1M |
| Orion-flash | 200 GB e 1M |
| Orion-pro | 1,2 TB e 2M |
| Orion-ultra | 4 TB e 4M |

Um modelo maior não quer dizer uma resposta melhor, porque a resposta é tão boa quanto o modelo real que você coloca por trás dele. O que o maior tem é uma janela de contexto mais longa, mais esforço para cada pergunta ([](jsagents:trying_harder)), uma memória melhor ([](jsagents:what_it_remembers)), e o direito de se gabar dele para os amigos.

> [!DEFINE] Janela de contexto
> Quanto do que ele mesmo escreveu numa conversa um modelo segura de uma vez, em tokens. Quando enche, a conversa é compactada numa página de anotações.

> [!DEFINE] Token
> Um pedacinho de palavra, de umas quatro letras. Tudo o que um modelo lê e escreve é contado neles.

> [!SEE] jsagents:loading_models, jsc:abandoned_buildings
