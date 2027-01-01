---
section: windows
order: 10
icon: jsc:monitor
---
# Conversar com um agente

Cada agente tem uma janela na área de trabalho, e nela você pergunta as coisas como se escrevesse para um amigo: para que serve um arquivo, como se diz alguma coisa em IQL, um programa ou uma página feita do zero, um erro para achar e corrigir. Ele já chega sabendo dos computadores do jogo, de IQL e de Sigma#, e o resto aprende lendo os seus arquivos, quando você deixa ([](jsagents:asking_first)).

## Como ter um no computador

As janelas rodam num computador da Standard ou mais novo com área de trabalho, no Frames, no Linux, nos BSDs e no quinceOS. Cada uma ocupa 180 MB de disco e 220 MB de memória, e as versões de terminal, 60 MB e 80 MB. Você deve:

1. Achar o disco do agente, que é software da Advanced: nos baús das construções abandonadas dessa era, menos nos escritórios, que só guardam o que a própria empresa fez, ou comprando de um Programador no nível mais alto ([](jsc:computer_villagers)).
2. Instalar por uma unidade, ou entregar o disco para o Mirror da rede e aí instalar pelo nome em qualquer computador ([](jsc:programs)). Os nomes são brent-desktop, gft-desktop e orion-desktop para as janelas, e brent, tome e orion para o terminal.
3. Conferir se uma máquina da rede está com um dos modelos do agente carregado ([](jsagents:loading_models)), e se um provedor responde por ele ([](jsagents:providers)).

## Perguntar

A janela abre com uma saudação e três sugestões para começar. Clicar numa delas só escreve a frase na caixa, para você completar ou enviar.

Escreva na caixa e aperte [[Enter]]. Para pular uma linha, use [[Shift]]+[[Enter]]. O sinal de mais ao lado da caixa anexa um arquivo do computador, e pode ser uma imagem. [[Ctrl]]+[[V]] faz o mesmo com o que você copiou no computador: arquivos, ou a tela, que o [[Print Screen]] copia. Uma imagem do seu próprio PC você pode soltar em cima da janela. Enquanto a resposta chega, o quadrado para ela, e o [[Esc]] também.

Você não precisa esperar ele terminar. O que você escreve enquanto ele trabalha fica esperando a vez em cima da caixa: o agente lê o primeiro entre um passo e outro, e o resto depois. O x ao lado de um tira ele da fila, e a seta para cima traz o último de volta para você escrever de outro jeito. Se você parar o agente eles continuam lá, e [[Enter]] com a caixa vazia faz ele continuar com eles.

No alto você escolhe o modelo que responde e, logo abaixo da lista de modelos, quanto ele se esforça ([](jsagents:trying_harder)). A linha no canto de baixo à esquerda diz qual máquina está rodando o modelo, com uma luz verde, ou vermelha quando nenhuma está. Clicar nela abre a tela dos provedores.

Quando o agente quer fazer alguma coisa, a pergunta dele aparece em cima da caixa, e nada anda até você responder.

## As suas conversas

Elas ficam no disco do próprio computador, na pasta `.brent`, `.gft` ou `.orion` de quem está usando, e as suas aparecem listadas à esquerda. Para apagar uma, passe o mouse nela e aperte o x duas vezes. As quarenta últimas ficam guardadas, e a próxima empurra a mais antiga para fora. São arquivos como outros quaisquer: vão junto se você copiar o disco, somem se ele se perder, e qualquer um que consiga ler o disco lê elas.

Uma conversa em que outra pessoa escreveu, ou que veio de outra máquina sua, ainda abre. Só que aí o agente lê ela como um texto que recebeu, e não como palavras suas, e a janela avisa.

Nas janelas do Brent e do Orion, passe o mouse na barra do alto à direita para ver quantas perguntas a conversa já fez para o seu provedor, e quantos tokens gastou, pela conta do provedor.

> [!NOTE] Fechar a janela interrompe a resposta que estava chegando. O que o agente fez até ali continua feito.

## Se algo der errado

> [!PROBLEM] O agente ainda não foi configurado, ou não consegue falar com os servidores da empresa dele.
> Nenhum provedor responde por esse modelo. O aviso diz o que está faltando, e o botão dele abre a tela dos provedores ([](jsagents:providers)).

> [!PROBLEM] É mais do que ele consegue ler.
> O modelo real por trás dele não aceita nem a última mensagem sozinha. Passe um arquivo menor, ou configure um modelo real com uma janela maior ([](jsagents:providers)).

> [!PROBLEM] Ele estava andando em círculos, e foi parado.
> A mesma coisa falhou do mesmo jeito várias vezes seguidas. Leia o que ele disse por último, que explica o que está atrapalhando, e diga como contornar aquilo.

> [!SEE] jsagents:ways_of_working, jsagents:goals, jsagents:what_it_remembers
