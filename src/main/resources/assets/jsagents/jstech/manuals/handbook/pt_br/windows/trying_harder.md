---
section: windows
order: 15
icon: minecraft:redstone_torch
---
# Quanto ele se esforça

O mesmo agente pode responder você de passagem, ou insistir numa coisa até ela ficar pronta. O que decide isso são duas escolhas suas: o modelo, e o esforço dele.

## Esforço

Os níveis são Baixo, Médio, Alto, Extra e Máx. Escolha um embaixo da lista de modelos, no alto da janela, ou com `/effort` num terminal. Quanto mais ele se esforça, mais ele pensa antes de responder, e mais você espera. Se você não escolher nada, um modelo pequeno ou médio usa o Médio, e um grande usa o Alto.

O esforço é o quanto ele pensa, e não até onde ele vai. Em qualquer nível, um agente dá quantos passos o trabalho precisar, e uma resposta maior do que o seu provedor escreve de uma vez continua sozinha.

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
| Pequeno | Vai até o Médio, 2 ajudantes |
| Médio | Vai até o Alto, 3 ajudantes |
| Grande | Vai até o Extra, 5 ajudantes |
| Gigante | Vai até o Máx., 8 ajudantes |

Os ajudantes são só do Brent Code ([](jsagents:brent_code)). Um modelo maior também lê um pedaço maior de um arquivo de cada vez, e esquece menos quando a conversa é compactada ([](jsagents:what_it_remembers)). E do Alto em diante, um grande que escreveu bastante, em três arquivos ou mais ou num trecho comprido de um só, pede para um segundo par de olhos conferir antes de dizer que terminou, e conserta o que eles acharem. Na conversa isso aparece como Segunda olhada. Um comando, um craft ou umas poucas linhas mudadas passam sem ela. Se quiser que confiram mesmo assim, é só pedir ao Brent Code, que ele manda um ajudante.

> [!NOTE] O modelo real por trás deles é o que você configurou no provedor, e o esforço dele também muda junto com o do jogo, quando o provedor aceita. Para os maiores valerem o espaço que ocupam, dê para eles o melhor modelo real que você tiver.

> [!CAUTION] Cada passo é um pedido ao seu provedor, e um trabalho comprido leva centenas deles. [[Esc]] para ele a qualquer hora, e um que só está se repetindo é parado para você.

Quando são as chaves de um servidor que respondem, o agente só se esforça até onde o dono do servidor deixa, que é o Alto, se ele não mudou ([](jsagents:server_keys)).

> [!SEE] jsagents:goals, jsagents:what_it_remembers, jsagents:loading_models
