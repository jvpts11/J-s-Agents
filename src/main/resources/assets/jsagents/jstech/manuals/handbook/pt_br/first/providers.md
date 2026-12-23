---
section: first
order: 20
icon: jsc:standard_access_point
---
# Configurar um provedor

Cada modelo dos agentes pode ter um provedor só dele, ou um só pode responder por todos os modelos de um agente. Qual modelo de verdade está por trás do Ode ou do Legend é escolha sua; o jogo nunca diz qual é e nunca escolhe por você.

## A tela

Abra-a na janela de qualquer agente, embaixo à esquerda, com `/providers` em um terminal, ou pela lista de Mods do jogo.

1. Escolha o agente à esquerda e o modelo ao lado dele.
2. Escolha o formato que o seu provedor fala: o da Anthropic ou o da OpenAI. A maioria dos provedores e quase todo programa para a sua própria máquina falam o da OpenAI.
3. Escreva o endereço dele e a sua chave. Um programa na sua própria máquina não tem chave: deixe vazio.
4. Escreva o nome do modelo exatamente como o seu provedor escreve.
5. Aperte Testar. Ele faz uma pergunta curta e diz quanto tempo a resposta levou.

Table: Endereços que funcionam

| Onde roda | Endereço |
| --- | --- |
| Anthropic | `https://api.anthropic.com` |
| OpenAI | `https://api.openai.com` |
| DeepSeek | `https://api.deepseek.com` |
| Ollama, na sua máquina | `http://localhost:11434` |
| LM Studio, na sua máquina | `http://localhost:1234` |

O GFT tem um campo a mais, Para imagens: o nome do modelo de imagens do seu provedor. Deixe vazio e o GFT desenha sozinho, em pixels, o que custa menos e tem mais personalidade.

> [!CAUTION] Um provedor na internet cobra por resposta, e um agente trabalhando responde muitas vezes a uma pergunta só. Ponha um limite na sua conta lá antes de soltar um deles em um projeto grande.

## Onde fica a sua chave

No arquivo `config/jsagents-client.toml` do seu jogo, e em nenhum outro lugar. Ela nunca é enviada a um servidor. Não dê esse arquivo a ninguém, e tire-o antes de passar adiante a pasta do seu jogo.

## Se algo der errado

> [!PROBLEM] A chave foi recusada.
> Ela está errada, ou é de outro provedor. Copie de novo, inteira.

> [!PROBLEM] Não há esse modelo, ou não há nada ali.
> O nome do modelo não está como o seu provedor escreve, ou o endereço tem um pedaço a mais. Um endereço termina onde os exemplos terminam.

> [!PROBLEM] Ninguém responde ali.
> O programa na sua máquina não está rodando, ou atende em outro número.

> [!SEE] jsagents:what_leaves, jsagents:server_keys
