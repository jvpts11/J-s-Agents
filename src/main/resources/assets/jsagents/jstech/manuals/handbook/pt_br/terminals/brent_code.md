---
section: terminals
order: 10
icon: minecraft:feather
---
# Brent Code

O Brent para o terminal. Fica aberto, trabalha na pasta em que você o começou, e escreve e compila programas ali. Instale o pacote brent, depois digite `brent`, ou `brent "o que você quer que seja feito"`.

## Modo plano

Shift e Tab ligam o modo plano. Nele o Brent lê e planeja e não pode mudar nada, diga o que disser. Quando o plano fica pronto você o aceita, deixando que ele mude arquivos à vontade ou pergunte antes de cada mudança, ou o manda planejar mais. A linha em que você escreve fica azul enquanto ele dura.

## Ajudantes

Para trabalho com partes que não esperam umas pelas outras o Brent manda ajudantes, listados com o que cada um está fazendo. Eles leem, e rodam comandos com o seu sim, e não mudam arquivo nenhum. Um modelo maior comanda mais deles ([](jsagents:trying_harder)). Cada um é uma conversa à parte para a máquina que serve o modelo, e para a conta do seu provedor.

Table: O que digitar

| Linha | O que faz |
| --- | --- |
| `/model` | Escolhe o modelo que responde |
| `/effort` | Escolhe quanto ele se esforça |
| `/plan` | Liga ou desliga o modo plano |
| `/clear` | Começa uma conversa nova |
| `/agents` | Lista os deixados trabalhando |
| `/resume` | Continua uma guardada neste computador |
| `/providers` | Abre a tela dos provedores |
| `/exit` | Devolve o prompt |
| `@arquivo` | Junta um arquivo ao que você pede |

Escape para o que está em andamento. Control e C também param, e na segunda vez saem.
