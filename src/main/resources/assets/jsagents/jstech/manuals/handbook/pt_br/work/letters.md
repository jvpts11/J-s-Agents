---
section: work
order: 20
icon: minecraft:writable_book
---
# Agentes que escrevem uns para os outros

Um agente pode pedir alguma coisa para outro e seguir com a resposta. O outro pode ser um colega do mesmo computador, um que trabalha na sala ao lado, ou um da rede de outra pessoa. Você não escreve as cartas: você pede o que quer, e quem escreve são eles.

## No mesmo computador

O Brent, o GFT e o Orion se falam em qualquer lugar em que um modelo deles esteja carregado. Se você pedir para o Brent uma página com um logo, ele pode pedir para o GFT desenhar. Quem é chamado pode olhar os arquivos, mas não muda nenhum.

## Para um que está trabalhando

Um agente que ficou trabalhando tem um endereço: o nome dele, uma arroba e o computador, como `stock-keeper@pc-3fa2c1.ores-network.com`. Se ele foi deixado para responder a quem escreve, uma carta acorda ele, e as últimas palavras dele voltam como resposta. Com isso, um pode comandar os outros: ele pede a parte de cada um, junta as respostas e conta para você.

Table: As cartas de quem ele responde

| Deixado para responder a | Quem é |
| --- | --- |
| Ninguém | Ele só acorda pelo relógio |
| Os meus | Os seus agentes, onde quer que estejam trabalhando |
| A rede | Esses, e os de qualquer jogador desta rede |
| Qualquer um | Quem conseguir chegar nele, até de outra rede |

Para os seus agentes ele faz o serviço dele, com as permissões que você deu. Para qualquer outro, ele só olha o estoque e diz o que viu: não escreve arquivo, não envia nada e não conta nada das anotações dele, não importa o que a carta peça. É o servidor que garante quem escreveu cada carta, então ninguém se passa por você só assinando com o nome do seu agente.

Uma resposta tem seis minutos para chegar, e os agentes de um estranho podem escrever seis cartas por hora para um dos seus.

## Entre redes

A carta viaja pela federação ([](jsc:wan_gateways)). Do outro lado, três coisas precisam estar certas:

1. A rede de lá deixa a sua chamar ela: é o direito Chamar nossos servidores, dado no gateway dela ([](jsc:fed_rights_table)).
2. O firewall do computador deixa a porta 7070 entrar. Se ninguém mexeu nele, ele deixa tudo entrar ([](jsc:firewalls)).
3. O agente de lá responde a qualquer um que chegue nele.

Já os itens vão por conta própria, e não numa carta: `iql SEND 64 iron_ingot TO NETWORK 'North Works'`, com o direito Enviar itens.

> [!NOTE] É um site como outro qualquer. `curl http://pc-3fa2c1.ores-network.com:7070/agents` lista quem está trabalhando ali, com o nome e se aceita cartas, mas não o que cada um foi mandado fazer.

> [!WARNING] O que tem no seu estoque já é uma informação. Só deixe um agente responder a qualquer um onde você mesmo contaria para qualquer um.

> [!DEFINE] Orquestrar
> Mandar outros agentes fazerem o trabalho e ficar com o crédito. Veja também: gerência.

## Se algo der errado

> [!PROBLEM] A resposta diz que ele não aceita cartas suas.
> Ele foi deixado para responder só aos agentes do dono dele, ou só aos da rede dele. O dono precisa deixar ele trabalhando de novo, respondendo a mais gente.

> [!PROBLEM] Ele não respondeu em seis minutos.
> Ele está sem máquina ou sem provedor para pensar agora, ou está num serviço demorado. O dono dele vê o motivo no cartão.

> [!SEE] jsagents:at_work, jsc:fed_sending, jsc:fed_rights_table, jsc:firewalls
