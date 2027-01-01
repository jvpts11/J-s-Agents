---
section: terminals
order: 10
icon: minecraft:feather
---
# Brent Code

É o Brent para o terminal, o que você chama para fazer programas. Ele fica aberto, trabalha na pasta em que você abriu ele, e escreve e compila programas ali mesmo. Ele roda até num computador sem área de trabalho. Para usar, você deve:

1. Instalar o pacote brent (a página [](jsagents:chatting) diz de onde ele vem).
2. Ir até a pasta do seu trabalho com o `cd`.
3. Digitar `brent`, ou `brent "o que você quer que seja feito"`.

Escreva o que você quer e aperte [[Enter]]. Ele lê, diz o que mudaria e pergunta, e aí você digita o número da resposta, ou escolhe com as setas ([](jsagents:asking_first)). Quando termina, ele conta o que fez e fica esperando a próxima.

## Acompanhar o trabalho

O que ele escreve aparece enquanto ele escreve, um arquivo linha por linha, e cada passo diz no que deu. Embaixo fica o que ele está fazendo, há quanto tempo, e quanto já escreveu. Do lado, o Blot, a gota de tinta, vai escrevendo junto.

Escreva quando quiser. O que você diz enquanto ele trabalha fica esperando numa caixa em cima da sua linha, e o Brent lê entre um passo e outro ([](jsagents:chatting)).

[[Shift]]+[[Tab]] muda quanto ele faz antes de perguntar, até o ponto de seguir sozinho ([](jsagents:ways_of_working)). Com `/goal` ele insiste até alguma coisa ficar como você quer ([](jsagents:goals)).

## O que demora

Um comando que ainda está rodando depois de dez minutos, ou que passa um minuto sem escrever nada, não se perde: ele continua em segundo plano, com um número, e o Brent olha como está, espera ou para ele. O que já é para demorar ele deixa em segundo plano desde o começo, quatro ao mesmo tempo no máximo. Eles param quando você sai do Brent ou do computador.

Um programa que pede linhas recebe as linhas. Elas aparecem embaixo do comando quando ele pergunta se pode rodar.

## Programas com janela

Antes de dizer que um programa está pronto, o Brent olha a janela dele: o que tem nela, em que lugar, e que cara ela ficou. A janela precisa estar aberta na área de trabalho que está na sua frente, e na primeira vez ele pergunta se pode olhar.

O que ele escreve fica dividido em arquivos, um para cada coisa que o programa faz, numa pasta só dele. `sigma run` dentro dessa pasta junta todos num programa e roda ([](jsc:sigma_entry_points)).

## Imagens

Mostre uma imagem e ele vê o que você está vendo. Ela aparece na sua linha como `[Image #1]`, e vai junto com o que você pedir enquanto estiver ali.

- [[Print Screen]] copia a área de trabalho, e com [[Alt]] só a janela da frente. [[Ctrl]]+[[V]] coloca ela na linha.
- Uma imagem copiada no gerenciador de arquivos se cola do mesmo jeito, e qualquer outro arquivo também.
- Uma imagem do seu próprio PC você arrasta de onde ela estiver e solta na janela do jogo.
- `@imagem.pix` chama uma da pasta, como qualquer arquivo. Se o nome tiver espaços, coloque entre aspas: `@"minha base.pix"`.

> [!NOTE] Alguns provedores não enxergam imagens, e o Brent avisa na hora em que você mostra uma. Mesmo assim ele fica sabendo dela, e pode perguntar para o Orion o que tem ali, se uma máquina da rede estiver com um modelo do Orion carregado.

## Modo plano

No modo plano, um dos modos por onde o [[Shift]]+[[Tab]] passa, o Brent lê e planeja, mas não consegue mudar nada, não importa o que ele diga. Os comandos que só olham, como o `dir` ou uma QUERY, continuam rodando. Quando o plano fica pronto, você pode aceitar deixando ele mudar os arquivos à vontade, aceitar pedindo que ele pergunte antes de cada mudança, ou mandar ele continuar planejando. Use ele para tudo que mexe em mais de um arquivo, porque corrigir um plano sai mais barato do que corrigir um programa.

## Ajudantes

Quando o trabalho tem partes que não dependem umas das outras, o Brent manda ajudantes, e mostra uma lista com o que cada um está fazendo. Eles leem, e rodam comandos com o seu sim, mas não mudam arquivo nenhum. Quanto maior o modelo, mais ajudantes ele comanda ([](jsagents:trying_harder)). Só que cada um deles é uma conversa separada, tanto para a máquina que roda o modelo quanto para a conta do seu provedor.

Table: O que digitar

| Linha | O que faz |
| --- | --- |
| `/model` | Escolhe o modelo que responde |
| `/effort` | Escolhe quanto ele se esforça |
| `/mode` | Escolhe quanto ele faz antes de perguntar |
| `/plan` | Liga ou desliga o modo plano |
| `/auto` | Deixa ele seguir sozinho, ou perguntar de novo |
| `/goal` | Define uma meta, ou diz como ela está |
| `/compact` | Compacta a conversa na memória dele |
| `/clear` | Começa uma conversa nova, de cabeça limpa |
| `/agents` | Lista os que ficaram trabalhando |
| `/resume` | Continua uma conversa guardada neste computador |
| `/providers` | Abre a tela dos provedores |
| `/help` | Lista estas linhas |
| `/exit` | Volta para o prompt |
| `@arquivo` | Junta um arquivo ou uma imagem ao que você pede |

[[Esc]] para o que estiver em andamento. [[Ctrl]]+[[C]] também para, e apertado duas vezes sem nada em andamento, sai do programa. A seta para cima traz de volta o que você já perguntou, [[Page Up]] mostra o que já subiu para fora da tela, e [[Ctrl]]+[[O]] mostra por extenso o que está dobrado.

## Outros jeitos de começar

Table: O que pode vir depois de `brent`

| Opção | O que faz |
| --- | --- |
| `-c` | Continua a última conversa da pasta |
| `-r` | Deixa você escolher uma |
| `-p` | Faz o que você pediu, escreve a resposta e sai |
| `--plan`, `--edits`, `--auto` | Começa nesse modo de trabalho |
| `--goal` | Trata o que você pediu como uma meta |
| `--effort high` | Faz ele se esforçar mais |

A página em que ele abre lista as últimas conversas daquela pasta. O `/resume` lista as outras depois delas, cada uma com a pasta dela. Quando uma diz que ficou pela metade, é porque o jogo fechou no meio dela, ou porque a meta dela ainda não foi cumprida. Abra ela e peça para o Brent continuar.

As conversas são as mesmas da janela, então uma que você começou aqui continua lá.

> [!SEE] jsagents:ways_of_working, jsagents:goals, jsagents:what_it_remembers
