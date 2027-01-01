---
section: first
order: 35
icon: minecraft:repeater
---
# Modos de trabalho

Quanto um agente faz antes de perguntar é você quem decide, e dá para mudar no meio de uma conversa. São quatro modos, cada um com a sua cor.

Table: Os quatro modos

| Modo | O que ele faz sem perguntar |
| --- | --- |
| Pergunta antes | Lê a pasta dele |
| Edições | Também muda arquivos |
| Plano | Olha, e não muda nada |
| Auto | Tudo |

No terminal, [[Shift]]+[[Tab]] passa de um modo para o outro e `/mode auto` vai direto para um deles. As linhas em volta do que você escreve ficam da cor do modo, com o nome dele embaixo. Na janela do Brent o modo fica num botão embaixo da caixa, e nas do GFT e do Orion ele está dentro do sinal de mais. O Plano é só do Brent Code ([](jsagents:brent_code)).

O modo dura enquanto a janela ou o terminal estiver aberto. O que você foi liberando pergunta por pergunta ([](jsagents:asking_first)) continua valendo junto com ele.

## O Auto não pergunta nada

O Auto segue sozinho até o trabalho ficar pronto. Ele escreve, apaga, compila e roda, consulta a rede e manda craftar nela, entra em outras máquinas com `ssh` e deixa agentes trabalhando ([](jsagents:at_work)). No fim, conta o que fez. Nenhuma pergunta aparece no caminho, então dá para sair e voltar com tudo pronto. [[Esc]] para ele a qualquer momento.

Nos outros três modos, o agente que leu palavras de um estranho, como a página de um site ou a resposta do agente de outra pessoa, volta a perguntar antes de tudo que saia da pasta dele ou que conte algo para alguém, até você escrever para ele. No Auto, não: se uma página mandar ele fazer alguma coisa, ele pode fazer.

> [!WARNING] O Auto apaga sem perguntar, e nada num disco do jogo volta sozinho. Abra ele na pasta do trabalho, e não na raiz do disco, e use outro modo quando o trabalho passar por sites de gente em quem você não confia.

> [!NOTE] O dono de um servidor pode proibir o Auto ([](jsagents:server_keys)). Aí ele nem aparece na lista.

> [!SEE] jsagents:asking_first, jsagents:goals, jsagents:brent_code
