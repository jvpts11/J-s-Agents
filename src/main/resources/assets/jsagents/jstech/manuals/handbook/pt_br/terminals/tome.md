---
section: terminals
order: 20
icon: minecraft:ender_pearl
---
# tome

O agente da ClosedAI para o terminal faz uma coisa e vai embora: `tome "diga quanto tempo um pedido vai demorar"`. Ele mostra o que mudaria, aceita um y de sim, um n de não ou um a de sempre, faz, e deixa no terminal o que fez, como qualquer comando.

Antes do pedido, `--effort high` faz ele se esforçar mais ([](jsagents:trying_harder)). Os outros dois também aceitam.

Ele também faz imagens, guardadas em Imagens na hora, já que um terminal não mostra nenhuma.

O que outro comando imprime pode ser passado a ele: `type error.log | tome "o que deu errado aqui?"`. De uma impressão longa ele fica sabendo o fim.
