---
section: owners
order: 10
icon: jsc:server_rack
---
# Chaves para um servidor inteiro

O dono de um servidor pode fazer ele responder por todos os jogadores que não têm um provedor próprio, com uma chave que o dono paga. Ninguém é obrigado: sem ela, o provedor de cada jogador responde direto da máquina dele, e o servidor não manda nada para lugar nenhum.

## Como configurar

Você deve:

1. Ligar o servidor uma vez, para ele escrever o `config/jsagents-server.toml`.
2. Preencher um provedor para cada modelo, ou um só para todos os modelos de um agente, como os comentários do arquivo explicam.
3. Ligar o servidor de novo, ou digitar `/jsagents reload`. Ele diz por quantos modelos o servidor responde agora, e o que está errado no arquivo, se tiver algo errado.

A partir daí, o que um jogador pergunta passa pelo servidor e vai para esse provedor. A chave não é enviada para jogador nenhum, e quando dá erro, eles só ficam sabendo de que tipo foi. Já o jogador que tem um provedor próprio para um modelo usa o dele, e o servidor nem fica sabendo.

Os comandos `/jsagents` são para operadores de nível 3 para cima, e para o console do servidor.

## O limite

Cada jogador pode fazer 30 perguntas por hora com as chaves do servidor, não importa quantos passos o agente dê em cada uma. A linha `questions_an_hour` muda esse número, e com 0 ninguém pergunta nada. O jogador vê quantas ainda tem em Servidor, na tela dos provedores.

Só que uma pergunta pode ser muito maior que a outra, então o que segura a sua conta de verdade é contado em tokens, somando o que é enviado e o que é respondido:

- `tokens_an_hour`: quanto as perguntas de um jogador podem gastar. São três milhões, se você não mudar, e 0 é sem limite.
- `all_tokens_an_hour`: a mesma coisa para todos os jogadores juntos. Vem em 0, que é sem limite.

O `/jsagents asked` lista quem perguntou quanto na última hora.

> [!CAUTION] O que os jogadores perguntam com a sua chave é perguntado em seu nome, e quem paga é você. O arquivo com a chave não deve sair da máquina do servidor. No lugar da chave, ele também pode apontar para uma variável de ambiente dessa máquina, com um nome que comece com `JSAGENTS_`: `key = "env:JSAGENTS_KEY"`.

Uma pergunta que passa de 60 passos conta como mais uma a cada 60 que ela continua.

## Esforço, e agentes trabalhando

- `most_effort`: o máximo que um agente se esforça com as suas chaves, não importa o que o jogador escolheu. Vem em alto.
- `most_steps`: quantas vezes uma pergunta pode chamar o seu provedor antes de ter que acabar. Vem em 0, que é quantas o trabalho precisar.
- `auto_mode`: se os jogadores podem deixar um agente seguir sozinho neste servidor, não importa de quem sejam as chaves ([](jsagents:ways_of_working)). Vem em true. Com false, uma meta ainda funciona, só que perguntando no caminho.
- `wakes_an_hour`: quantas vezes por hora cada agente deixado trabalhando pode acordar, seja de quem forem as chaves que respondem por ele. Vem em 30, e com 0 ninguém consegue deixar nenhum. Eles usam as suas chaves enquanto o jogador está fora, se o jogador aceitou isso.
- `/jsagents duties` lista os agentes trabalhando. Com `pause` ou `retire` e um nome, um endereço ou um jogador, ele pausa ou tira esses agentes.

Para esses jogadores o GFT desenha sozinho, porque as chaves do servidor não fazem imagens.

> [!SEE] jsagents:providers, jsagents:at_work
