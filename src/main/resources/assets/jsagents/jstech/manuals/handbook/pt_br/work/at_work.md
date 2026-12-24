---
section: work
order: 10
icon: minecraft:clock
---
# Deixar um trabalhando

Um agente pode ficar num computador e cuidar de um serviço sozinho: olhar o estoque a cada dez minutos, mandar o que sobra para outra rede, começar um craft quando algo está acabando. Ele continua depois que você fecha a janela e, num servidor que tenha chaves próprias, até depois que você sai do mundo.

## O que ele precisa

- O programa de terminal do agente, no computador em que ele vai trabalhar: brent, tome ou orion.
- Esse computador ligado, e o lugar dele carregado, com alguém por perto ou com alguma coisa que mantenha os chunks carregados. Enquanto ele estiver desligado ou descarregado, o agente dorme, e depois continua sozinho.
- O modelo dele carregado numa máquina da rede, e um provedor que responda: o seu, enquanto você está no mundo, e o do servidor, enquanto não está.

## Como deixar um

Você deve:

1. Pedir numa conversa, dizendo o que ele deve fazer e de quanto em quanto tempo: "deixe um agente aqui que guarde 640 de ferro e mande o resto para a North Works". O mínimo é de 2 em 2 minutos, a não ser que o servidor deixe acordar mais de 30 vezes por hora, e o máximo é uma vez a cada 24 horas, em tempo real.
2. Ler o que ele mostra. Ele testa os comandos primeiro, e depois mostra o que deixaria: o nome, o que acorda ele, as cartas de quem ele responde, cada comando que pode digitar, as pastas em que pode ler e escrever, quem responde por ele enquanto você está fora, e as instruções. Clique nas instruções para abrir elas inteiras, e leia tudo, porque o Sim não espera você terminar.
3. Dizer sim. É a última pergunta que existe: daí em diante ele faz o que o cartão dizia, e mais nada.

Ele usa o modelo e o esforço da conversa em que você pediu. E pode ficar neste computador ou em outro da rede, desde que esse outro deixe os outros computadores trabalharem nele, o que fica em Programas remotos, nas Configurações dele.

Deu certo quando ele aparece em Trabalhando, à esquerda da janela do agente. Ele acorda pela primeira vez na hora, então a primeira linha dele ali não demora.

Table: O que você pode liberar para ele

| Permissão | O que quer dizer |
| --- | --- |
| `iql query` | Ele olha a rede e não muda nada |
| `iql craft`, `iql drop` | Só aquele comando, e nenhum outro |
| `iql send 'North Works'` | Ele envia itens para aquela rede, e para nenhuma outra |
| `dir` | Aquele comando do prompt |
| Uma pasta | Ele lê e escreve ali, além da pasta dele |

Uma permissão para o `iql` inteiro, para enviar para qualquer lugar ou para um disco inteiro não existe de jeito nenhum.

## Cuidar deles

Trabalhando, à esquerda de cada janela, lista os seus e os outros que estão no computador. No terminal, é o `/agents`. Cada um dos seus você pode pausar, acordar na hora ou tirar de vez. Quem estiver no computador em que um deles trabalha também pode pausar ele, seja de quem for, e aí só o dono, sentado naquele mesmo computador, faz ele continuar. Você pode ter até 24 trabalhando.

A pasta dele fica na pasta pessoal, dentro de `Agents`, com o nome dele. Nela tem o `log.txt`, com o que ele fez a cada vez, e o `notes.md`, que ele escreve para si mesmo, e que é tudo o que ele lembra de uma vez para a outra. Quando você tira ele, a pasta fica.

Se algo precisar de você, ele avisa na tela do computador, e também no seu chat, enquanto você estiver no mundo.

## Se algo der errado

> [!PROBLEM] O cartão dele diz que ele não consegue responder, mas ele não está pausado.
> Nenhuma máquina está com o modelo dele carregado, ou ninguém pode responder por ele agora. Isso não custa nada, então ele espera, e tenta de novo a cada vez que deveria acordar. Carregue o modelo de novo, ou volte para o mundo.

> [!PROBLEM] Ele se pausou sozinho.
> O provedor recusou ele ou parou no meio três vezes seguidas: chave recusada, conta sem crédito, um modelo que ele não conhece. O cartão diz qual foi. Resolva isso e aperte Continuar.

> [!PROBLEM] Ele nunca acorda quando eu saio.
> Sem você no mundo, o seu jogo não tem como perguntar para o seu provedor. Aí só um servidor com chaves próprias ([](jsagents:server_keys)) consegue responder, e só se você já tinha dito sim para esse servidor antes de deixar o agente ali: o cartão mostra isso em Sem você.

> [!PROBLEM] Ele diz que foi deixado com outro provedor.
> O seu sim foi para o provedor que você tinha naquela hora. Deixe ele trabalhando de novo, e o novo responde.

> [!PROBLEM] Ele acordou tantas vezes quanto este servidor deixa.
> Quem decide quantas vezes por hora um deles pode acordar é o dono do servidor. Ele espera, e continua sozinho na hora seguinte.

> [!CAUTION] Ele gasta sem você ver. O seu jogo só responde pelos agentes para os quais você disse sim, com no máximo 400 pedidos por hora para cada um e 1.200 para todos juntos. O cartão mostra quantos já foram, e Retirar todas as suas permissões, em Trabalhando, acaba com todos eles, em qualquer servidor.

> [!SEE] jsagents:letters, jsc:iql
