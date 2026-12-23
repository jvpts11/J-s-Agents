---
section: work
order: 10
icon: minecraft:clock
---
# Deixar um trabalhando

Um agente pode ficar em um computador e cuidar sozinho de um serviço: olhar o estoque a cada dez minutos, mandar o que sobra para outra rede, começar um craft quando algo está acabando. Ele continua depois que você fecha a janela e, em um servidor, depois que você sai do mundo.

## Como deixar um

1. Peça em uma conversa, com o que ele deve fazer e de quanto em quanto tempo: "deixe um agente aqui que guarde 640 de ferro e mande o resto para a North Works".
2. Ele testa os comandos primeiro e depois mostra o que deixaria: o nome, o que o acorda, cada comando que pode digitar, as pastas em que pode escrever e as instruções. Clique nas instruções para ler todas.
3. Diga sim. É a última pergunta que existe: dali em diante ele faz o que o cartão dizia, e mais nada.

Ele usa o modelo e o esforço da conversa em que você pediu, neste computador ou em outro da rede que tenha instalado o programa de terminal do agente.

## Cuidar deles

Trabalhando, à esquerda de cada janela, lista os seus e os outros do computador; em um terminal é `/agents`. Cada um pode ser pausado, acordado na hora ou tirado de vez. A pasta dele, `Agents` e o nome dele na pasta pessoal, tem o `log.txt`, com o que ele fez a cada vez, e o `notes.md`, que ele escreve para si mesmo.

Quando algo precisa de você, ele avisa na tela do computador.

> [!PROBLEM] Ele foi pausado sozinho.
> Três vezes seguidas ele não conseguiu responder. O cartão dele diz por quê: nenhuma máquina serve o modelo, ou nenhum provedor respondeu. Resolva isso e aperte Continuar.

> [!PROBLEM] Ele nunca acorda quando eu saio.
> Sem você, o seu jogo não tem como perguntar ao seu provedor. Só um servidor com chaves próprias ([](jsagents:server_keys)) pode responder nessa hora.

> [!CAUTION] Ele gasta sem você olhando. O seu jogo não responde por nenhum agente além daqueles a que você disse sim, e no máximo 400 pedidos por hora para cada um.

> [!SEE] jsagents:letters, jsc:iql
