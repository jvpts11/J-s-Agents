---
section: windows
order: 15
icon: minecraft:redstone_torch
---
# Quanto ele se esforça

O mesmo agente pode responder a você de passagem ou insistir em uma coisa até ela ficar pronta. Duas escolhas decidem isso: o modelo e o esforço dele.

## Esforço

Baixo, Médio, Alto, Extra e Máx. Escolha um embaixo dos modelos, no alto da janela, ou com `/effort` em um terminal. Quanto mais ele se esforça, mais pensa antes de responder, mais passos dá em uma pergunta e mais você espera.

## O que um modelo maior dá

Um modelo pequeno responde rápido e segura poucos tokens da máquina. Um grande precisa de uma sala cheia de placas, e é isto que elas compram:

Table: O que cada tamanho de modelo consegue

| Tamanho | Esforça-se até | Passos por pergunta | Ajudantes |
| --- | --- | --- | --- |
| Pequeno: Ode, GFT-Tiny, Orion-nano | Médio | 20 | 2 |
| Médio: Poem, GFT-Medium, Orion-flash | Alto | 60 | 3 |
| Grande: Masterpiece, Epic, GFT-Large, Orion-pro | Extra | 120 | 5 |
| Os maiores: Legend, Big-Chungus, Orion-ultra | Máx. | 300 | 8 |

Um maior também lê mais de um arquivo de cada vez. Do Alto em diante, um grande faz um segundo par de olhos conferir o que mudou antes de dizer que terminou, e conserta o que eles acharem. Na conversa isso aparece como Segunda olhada.

> [!NOTE] O modelo de verdade por trás deles é o que você configurou no provedor. O esforço dele é ajustado junto com o do jogo, quando o provedor aceita um. Para que os maiores valham o espaço que ocupam, dê a eles o melhor modelo de verdade que você tiver.

> [!CAUTION] Cada passo é um pedido ao seu provedor. O Big-Chungus no Máx. pode fazer 300 deles em uma pergunta só.

> [!SEE] jsagents:loading_models, jsagents:providers
