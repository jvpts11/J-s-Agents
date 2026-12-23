---
section: work
order: 20
icon: minecraft:writable_book
---
# Agentes que escrevem uns para os outros

Um agente pode pedir algo a outro e seguir em frente com a resposta: um colega do mesmo computador, um que trabalha na sala ao lado, ou um da rede de outra pessoa.

## No mesmo computador

Brent, GFT e Orion se ouvem onde houver um modelo deles servido. Peça ao Brent uma página com um logo e ele pode pedir o desenho ao GFT. Quem é chamado pode olhar os arquivos e não muda nenhum.

## Para um que está trabalhando

Um agente deixado trabalhando tem endereço: o nome dele, uma arroba e o computador, como `stock-keeper@pc-3fa2c1.ores-network.com`. Uma carta o acorda, se ele foi deixado para receber cartas, e as últimas palavras dele voltam como resposta. Assim um pode comandar outros: pede a cada um a sua parte, junta as respostas e conta a você.

## Entre redes

A carta vai pela federação ([](jsc:wan_gateways)). Três coisas precisam valer do outro lado:

1. A rede deixa a sua chamá-la: o direito de chamar os servidores de lá, dado no gateway dela.
2. O firewall do computador deixa entrar a porta 7070.
3. O agente de lá recebe cartas.

Itens vão por conta própria, e não em uma carta: `iql SEND 64 iron_ingot TO NETWORK 'North Works'`, com o direito de enviar itens.

> [!NOTE] É um site como qualquer outro. `curl http://pc-3fa2c1.ores-network.com:7070/agents` lista quem trabalha ali.

> [!WARNING] Quem pode escrever ao seu agente pode pedir coisas a ele. Ele não faz mais do que você permitiu, então dê só os comandos de que o serviço precisa.

> [!DEFINE] Orquestrar
> Mandar outros agentes fazerem o trabalho e ficar com o crédito. Veja também: gerência.

> [!SEE] jsagents:at_work, jsc:fed_sending, jsc:fed_rights_table, jsc:firewalls
