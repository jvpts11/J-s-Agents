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

## Modo plano

[[Shift]]+[[Tab]] liga o modo plano. Nele o Brent lê e planeja, mas não consegue mudar nada, não importa o que ele diga. Quando o plano fica pronto, você pode aceitar deixando ele mudar os arquivos à vontade, aceitar pedindo que ele pergunte antes de cada mudança, ou mandar ele continuar planejando. A linha em que você escreve fica azul enquanto o modo durar. Use ele para tudo que mexe em mais de um arquivo, porque corrigir um plano sai mais barato do que corrigir um programa.

## Ajudantes

Quando o trabalho tem partes que não dependem umas das outras, o Brent manda ajudantes, e mostra uma lista com o que cada um está fazendo. Eles leem, e rodam comandos com o seu sim, mas não mudam arquivo nenhum. Quanto maior o modelo, mais ajudantes ele comanda ([](jsagents:trying_harder)). Só que cada um deles é uma conversa separada, tanto para a máquina que roda o modelo quanto para a conta do seu provedor.

Table: O que digitar

| Linha | O que faz |
| --- | --- |
| `/model` | Escolhe o modelo que responde |
| `/effort` | Escolhe quanto ele se esforça |
| `/plan` | Liga ou desliga o modo plano |
| `/clear` | Começa uma conversa nova |
| `/agents` | Lista os que ficaram trabalhando |
| `/resume` | Continua uma conversa guardada neste computador |
| `/providers` | Abre a tela dos provedores |
| `/help` | Lista estas linhas |
| `/exit` | Volta para o prompt |
| `@arquivo` | Junta um arquivo ao que você pede |

[[Esc]] para o que estiver em andamento. [[Ctrl]]+[[C]] também para, e apertado duas vezes sem nada em andamento, sai do programa. A seta para cima traz de volta o que você já perguntou, e [[Page Up]] mostra o que já subiu para fora da tela.

As conversas são as mesmas da janela, então uma que você começou aqui continua lá.

> [!SEE] jsagents:asking_first, jsagents:trying_harder, jsagents:tome
