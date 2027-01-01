---
section: windows
order: 17
icon: minecraft:target
---
# Dar uma meta para ele

Uma pergunta acaba quando o agente responde. Já uma meta só acaba quando vira verdade. Diga como você quer que as coisas fiquem, e o agente insiste, rodada após rodada, até ficar assim, ou até conseguir dizer por que não dá. Para isso, você deve:

1. Digitar `/goal` e o que você quer, num terminal ou na caixa de uma janela: `/goal uma página com todas as vendas do dia, que abra na hora`. Na janela, o menu embaixo da caixa tem a opção Definir uma meta, que já escreve o começo para você.
2. Esperar ele dizer como alguém saberia que a meta foi cumprida. São de uma a quatro condições, e elas ficam em cima da conversa dali em diante.
3. Deixar ele trabalhar. Quando ele acha que terminou, outro agente, que não fez nada daquilo, confere cada condição, com um número quando existe um: `340 ms`.
4. Se alguma condição ainda não vale, começa outra rodada. Quando todas valem, a meta está cumprida.

Coloque você mesmo os números na meta, porque eles viram as condições. "Uma página rápida" é questão de gosto, e "uma página que responde em menos de 200 ms" não é.

Enquanto trabalha numa meta ele segue sozinho, como no Auto ([](jsagents:ways_of_working)). Onde o servidor proíbe isso, ele pergunta como sempre, e aí a meta só anda enquanto você estiver ali para responder.

## Parar e continuar

A meta fica guardada junto com a conversa enquanto o agente trabalha nela, então se o jogo fechar no meio você só perde os últimos passos. Abra a conversa de novo e a meta está onde parou.

[[Esc]] para o agente e guarda a meta. Para continuar, aperte [[Enter]] com a linha vazia, ou escolha Continuar a meta no menu da janela. O que você escrever vai junto. `/goal clear` larga a meta, e `/goal` sozinho diz como ela está.

Ele desiste sozinho quando nada mudou nas últimas rodadas, ou quando descobre que o que você quer não tem como acontecer ali. O motivo fica junto das condições.

Uma rodada terminada fica dobrada em duas linhas, uma com o que foi feito e outra com o que isso mudou. [[Ctrl]]+[[O]] mostra todos os passos dela.

> [!CAUTION] Cada rodada são muitos pedidos ao seu provedor, e conferir as condições é trabalho de mais um agente. A linha em cima das condições conta quanto já foi escrito.

> [!SEE] jsagents:ways_of_working, jsagents:trying_harder
