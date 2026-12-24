---
section: windows
order: 15
icon: minecraft:redstone_torch
---
# Quanto ele se esforça

O mesmo agente pode responder você de passagem, ou insistir numa coisa até ela ficar pronta. O que decide isso são duas escolhas suas: o modelo, e o esforço dele.

## Esforço

Os níveis são Baixo, Médio, Alto, Extra e Máx. Escolha um embaixo da lista de modelos, no alto da janela, ou com `/effort` num terminal. Quanto mais ele se esforça, mais ele pensa antes de responder, mais passos dá numa pergunta, e mais você espera. Se você não escolher nada, um modelo pequeno ou médio usa o Médio, e um grande usa o Alto.

> [!DEFINE] Passo
> Uma tentativa do agente na sua pergunta: ele lê um arquivo, ou roda um comando, e olha no que deu. Uma pergunta sobre o tempo leva um passo só, já um programa que não compila leva dezenas.

## O que um modelo maior dá

Um modelo pequeno responde rápido e segura poucos tokens da máquina. Já um grande precisa de uma sala cheia de placas. Os modelos vêm em quatro tamanhos:

- Pequeno: Ode, GFT-6.7-Tiny, Orion-nano e Orion-flash-lite.
- Médio: Poem, GFT-6.7-Medium e Orion-flash.
- Grande: Masterpiece, Epic, GFT-6.7-Large e Orion-pro.
- Gigante: Legend, GFT-6.9-Big-Chungus e Orion-ultra.

E é isso aqui que as placas compram ({{table}}).

Table: O que cada tamanho de modelo consegue

| Tamanho | O que consegue |
| --- | --- |
| Pequeno | Vai até o Médio, 20 passos, 2 ajudantes |
| Médio | Vai até o Alto, 60 passos, 3 ajudantes |
| Grande | Vai até o Extra, 120 passos, 5 ajudantes |
| Gigante | Vai até o Máx., 300 passos, 8 ajudantes |

Os passos são o máximo que uma pergunta gasta com o modelo no esforço máximo dele, e os ajudantes são só do Brent Code ([](jsagents:brent_code)). Um modelo maior também lê um pedaço maior de um arquivo de cada vez. E do Alto em diante, um grande pede para um segundo par de olhos conferir o que ele mudou antes de dizer que terminou, e conserta o que eles acharem. Na conversa isso aparece como Segunda olhada.

> [!NOTE] O modelo real por trás deles é o que você configurou no provedor, e o esforço dele também muda junto com o do jogo, quando o provedor aceita. Para os maiores valerem o espaço que ocupam, dê para eles o melhor modelo real que você tiver.

> [!CAUTION] Cada passo é um pedido ao seu provedor. O Big-Chungus no Máx. pode fazer 300 deles para uma pergunta só.

Quando são as chaves de um servidor que respondem, o agente só se esforça até onde o dono do servidor deixa, que é o Alto, se ele não mudou ([](jsagents:server_keys)).

> [!SEE] jsagents:loading_models, jsagents:providers
