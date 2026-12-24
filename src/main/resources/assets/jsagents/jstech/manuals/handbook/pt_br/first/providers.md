---
section: first
order: 20
icon: jsc:standard_access_point
---
# Configurar um provedor

O provedor é quem responde de verdade quando um agente do jogo responde, então sem um deles nenhum agente fala nada. Cada modelo pode ter um provedor só dele, ou um só pode responder por todos os modelos de um agente. Qual modelo de verdade fica por trás do Ode ou do Legend é você quem escolhe: o jogo não diz e nunca escolhe por você.

## Qual tipo escolher

- Um serviço na internet: você abre uma conta lá, cria uma chave e paga pelo que perguntar. Ele responde rápido e bem, não importa a máquina que você tem.
- Um programa na sua própria máquina, como o Ollama ou o LM Studio, com um modelo que você baixa para dentro dele. Não custa nada e nada sai da máquina, só que o modelo ocupa a memória da sua placa de vídeo, e o jogo também quer um pedaço dela.

Nos dois casos, o modelo real precisa saber usar ferramentas, porque é assim que um agente lê um arquivo ou roda um comando. A maioria dos grandes sabe, e muitos dos pequenos não. E para o Orion ver a tela, ele também precisa aceitar imagens.

## A tela

Ela abre pela janela de qualquer agente, no canto de baixo à esquerda, com `/providers` num terminal, ou pela lista de mods do jogo, no botão de configuração do J's Agents. Nela, você deve:

1. Escolher o agente à esquerda, e o modelo ao lado dele.
2. Escolher o formato que o seu provedor fala, o da Anthropic ou o da OpenAI. A maioria dos provedores, e quase todo programa para rodar na sua máquina, fala o da OpenAI.
3. Escrever o endereço dele em Endereço, e a sua chave em Chave. Um programa na sua própria máquina não tem chave, então deixe vazio.
4. Escrever o nome do modelo real igualzinho ao que o seu provedor escreve.
5. Apertar Testar. Ele faz uma pergunta curta, e se aparecer Respondeu em tantos segundos, o agente já pode trabalhar.
6. Marcar O mesmo em todo o Brent, ou em todo o agente que for, se quiser que esse provedor responda pelos outros modelos dele também. Depois, apertar Pronto.

Table: Endereços que funcionam

| Onde roda | Endereço |
| --- | --- |
| Anthropic | `https://api.anthropic.com` |
| OpenAI | `https://api.openai.com` |
| DeepSeek | `https://api.deepseek.com` |
| Ollama, na sua máquina | `http://localhost:11434` |
| LM Studio, na sua máquina | `http://localhost:1234` |

Com o formato da OpenAI, o GFT tem um campo a mais, Para imagens, que é o nome do modelo de imagens do seu provedor. Se você deixar vazio, o GFT desenha sozinho, em pixels, o que sai mais barato e tem mais personalidade.

> [!CAUTION] Um provedor na internet cobra por resposta, e um agente trabalhando responde muitas vezes para uma pergunta só. Então coloque um limite de gasto na sua conta lá antes de soltar um deles num projeto grande.

Um endereço na internet precisa começar com `https`. Para um `http` simples o jogo nunca manda a chave, porque qualquer um no caminho conseguiria ler. Já para a sua própria máquina, ou a rede da sua casa, o `http` simples serve.

Um programa na sua máquina também decide quanto da conversa o modelo dele segura. Coloque 16.384 tokens ou mais: com menos do que isso, ele esquece as instruções de como usar as ferramentas.

## Onde fica a sua chave

Fica numa pasta sua, na sua máquina, a `.jsagents`, no arquivo `keys.toml`, e em nenhum outro lugar. Ela não fica na pasta do jogo, então nenhum modpack que você fizer ou mandar leva ela junto, e ela nunca vai para um servidor. E uma chave só é usada para o endereço em que você digitou ela, nunca para outro.

Já o endereço e o nome do modelo ficam no `config/jsagents-client.toml`, sem a chave. Um modpack pode trazer esse arquivo com um endereço dele, e aí o jogo diz para onde as suas palavras iriam, e espera o seu sim antes de perguntar para alguém novo.

## Se algo der errado

> [!PROBLEM] A chave foi recusada.
> Ela está errada, ou é de outro provedor. Copie de novo, inteira.

> [!PROBLEM] Não há esse modelo, ou não há nada ali.
> O nome do modelo não está como o seu provedor escreve, ou o endereço tem um pedaço a mais. Ele precisa terminar onde os exemplos terminam.

> [!PROBLEM] Ninguém responde ali.
> O programa da sua máquina não está rodando, ou atende em outro número.

> [!PROBLEM] Responde, mas não aceita ferramentas.
> Esse modelo real só sabe conversar. Escolha outro que saiba usar ferramentas, no mesmo provedor, se ele tiver algum.

> [!PROBLEM] Sem crédito.
> A conta está sem dinheiro, ou chegou no limite que você colocou lá.

> [!SEE] jsagents:what_leaves, jsagents:server_keys
