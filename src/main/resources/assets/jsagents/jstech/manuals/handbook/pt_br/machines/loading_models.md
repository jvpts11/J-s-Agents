---
section: machines
order: 20
icon: jsc:ai_server
---
# Carregar um modelo

Um modelo parado num disco só ocupa espaço. Quando você carrega ele, ele vai para a memória de uma máquina, e a partir daí todos os computadores daquela rede têm o agente. Essa máquina pode ser o próprio computador em que você está sentado, ou um AI Server a três salas dali.

## Como carregar um

Você deve:

1. Colocar o pen drive numa Estação de Encaixe ([](jsc:dock_station)), ou o disco num slot de disco de um computador da rede, e copiar o arquivo do modelo, que termina em `.mdl`, para um disco da máquina que vai rodar ele.
2. Instalar nessa máquina um serviço de inferência, como o vServe, ou um framework de IA ([](jsc:ai_frameworks)). Para as placas de vídeo dela trabalharem, precisa ser um framework da Standard em diante, ou o OpenCompute junto com o serviço. Só com o serviço, quem faz tudo são os processadores, e bem devagar.
3. Abrir o Neural Manager, escolher o modelo, apertar Carregar e escolher a máquina ([](jsc:neural_manager)).

Deu certo quando a luz no canto de baixo à esquerda da janela do agente fica verde, com o nome da máquina do lado.

Os pesos vão para a memória de vídeo das placas, e o que não couber vai para a memória do sistema, que é dez vezes mais lenta. A janela de contexto fica com o que sobrar, então um modelo que você achou com uma de 200K tokens pode carregar num computador comum com 16K, e aí ele esquece mais cedo o que foi dito. A barra no alto à direita das janelas do Brent e do Orion mostra quanto ele tem.

Nas placas, ao lado dos pesos, fica cada conversa que o modelo está tendo, e quanto mais comprida ela fica, mais espaço ocupa. Uma que está parada enquanto outras são respondidas pode ir para a memória do sistema, e volta para as placas quando você continuar. A página [](jsc:models_on_the_cards) explica como uma máquina divide as placas dela, e o Neural Manager mostra isso.

## Modelos de outra rede

Um modelo carregado numa rede federada também responde na sua, desde que aquela rede deixe a sua chamar ele ([](jsc:wan_gateways)). O `/model` e a lista no alto de uma janela dizem de quem é a máquina: "Legend, servido por legend-1 (AI Network)". As máquinas da sua própria rede sempre são usadas primeiro.

## Quantos de uma vez

Enquanto é respondida, uma conversa segura uma parte dos tokens por tick da máquina, um para cada milhão de parâmetros do modelo. São 8.000 para o Ode e quatro milhões para o Big-Chungus ([](jsagents:finding_models)). Quando a máquina não tem mais nenhum sobrando, a próxima pergunta espera, por ordem de chegada. Com mais placas, ou o mesmo modelo carregado numa segunda máquina, dá para atender mais gente.

## Se algo der errado

> [!PROBLEM] O agente não tem onde pensar.
> Nenhuma máquina da rede deste computador está com o modelo carregado. Carregue ele, ou escolha outro no alto da janela.

> [!PROBLEM] O agente perdeu a máquina dele.
> A máquina desligou, ou alguém descarregou o modelo no meio da resposta. Carregue de novo e pergunte outra vez.

> [!PROBLEM] Ele está esperando uma máquina com espaço.
> Tem gente sendo atendida antes. A janela mostra quantos estão na sua frente.

> [!PROBLEM] Ele diz que você é o próximo, e a sua vez nunca chega.
> A máquina é lenta demais para o modelo: ela não faz, por tick, os tokens que uma resposta segura. Ponha as placas para trabalhar com um framework, coloque mais placas até os pesos caberem na memória de vídeo, ou carregue um modelo menor.

> [!SEE] jsagents:finding_models, jsagents:trying_harder
