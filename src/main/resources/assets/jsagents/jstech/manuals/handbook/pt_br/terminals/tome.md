---
section: terminals
order: 20
icon: minecraft:ender_pearl
---
# tome

O agente da ClosedAI para o terminal faz uma coisa só e vai embora: `tome "diga quanto tempo um pedido vai demorar"`. Coloque o que você quer entre aspas. Ele mostra o que mudaria, e você digita y para sim, n para não, ou a para ele não perguntar mais sobre mudanças. Aí ele faz, e deixa no terminal o que fez, como qualquer outro comando. Para instalar, o nome é tome ([](jsagents:chatting)).

Ele responde com o último modelo que você escolheu na janela do GFT. O que vem antes do pedido diz como ele deve trabalhar:

- `--auto` deixa ele seguir sozinho, e `--edits` deixa ele mudar arquivos sem perguntar ([](jsagents:ways_of_working));
- `--goal` trata o pedido como uma meta ([](jsagents:goals));
- `-c` continua a última conversa da pasta;
- `--effort high` faz ele se esforçar mais ([](jsagents:trying_harder)).

Ele escreve uma linha para cada coisa que faz, com quanto tempo levou, e uma no fim com o total.

Ele também faz imagens, e já guarda elas em Imagens na hora, porque um terminal não mostra nenhuma.

Dá para passar para ele o que outro comando escreveu: `type error.log | tome "o que deu errado aqui?"`. Se for muita coisa, ele recebe só o final. E ele lê isso como um texto, e não como palavras suas, então nada que estiver ali consegue dar ordens para ele em seu nome.

[[Esc]] para ele no meio. O que ele já tinha feito até ali continua feito.

> [!PROBLEM] Ele diz que responde a uma pessoa no terminal, não a um script.
> Quem digitou foi um script ou uma tarefa agendada, e aí não teria ninguém para dizer sim. Para um trabalho sem ninguém por perto, deixe um agente cuidando dele ([](jsagents:at_work)).

> [!SEE] jsagents:gft, jsagents:brent_code
