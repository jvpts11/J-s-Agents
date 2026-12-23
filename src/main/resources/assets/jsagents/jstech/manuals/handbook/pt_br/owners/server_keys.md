---
section: owners
order: 10
icon: jsc:server_rack
---
# Chaves para um servidor inteiro

O dono de um servidor pode fazer com que ele responda por todo jogador que não tem provedor próprio.

## Como configurar

1. Ligue o servidor uma vez: ele escreve o `config/jsagents-server.toml`.
2. Preencha um provedor para cada modelo, ou um só para todos os de um agente, como os comentários do arquivo explicam.
3. Ligue o servidor de novo, ou digite `/jsagents reload`.

O que um jogador pergunta passa então pelo servidor até esse provedor. Nenhuma chave é enviada a jogador nenhum, e um erro diz só de que tipo foi. Um jogador com um provedor próprio para um modelo usa o dele, e o servidor não fica sabendo de nada.

## O limite

Cada jogador pode fazer 30 perguntas por hora com as chaves do servidor, não importa quantos passos o agente dê em cada uma. A linha `questions_an_hour` muda isso, e 0 desliga para todos. Os jogadores veem o que lhes resta em Este servidor, na tela dos provedores.

> [!CAUTION] O que os jogadores perguntam com a sua chave é perguntado em seu nome, e pago por você. O arquivo com a chave é só da máquina do servidor.

Uma pergunta de mais de 60 passos conta como mais uma a cada 60 que continua.

## Esforço, e agentes trabalhando

- `most_effort`: o máximo que um agente se esforça com as suas chaves, seja qual for a escolha do jogador. É alto, se ninguém mudar.
- `wakes_an_hour`: quantas vezes por hora cada agente deixado trabalhando pode acordar. São 30, se ninguém mudar, e com 0 ninguém deixa nenhum. Eles usam as suas chaves enquanto o jogador está fora.

Para esses jogadores o GFT desenha sozinho: as chaves do servidor não fazem imagens.
