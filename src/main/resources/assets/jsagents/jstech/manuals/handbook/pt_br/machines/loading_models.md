---
section: machines
order: 20
icon: jsc:ai_server
---
# Carregar um modelo

Um agente responde em qualquer computador de uma rede que tenha um dos modelos dele carregado em alguma máquina. Pode ser a própria mesa em que você está sentado ou um AI Server a três salas dali.

## Como carregar um

1. Ponha o pendrive ou o disco em um computador da rede e copie o arquivo do modelo, que termina em `.mdl`, para um disco da máquina que vai rodá-lo.
2. Instale nela um serviço de inferência, como o vServe, ou um framework de IA ([](jsc:ai_frameworks)).
3. Abra o Neural Manager, escolha o modelo e aperte Carregar ([](jsc:neural_manager)).

Os pesos vão para a memória de vídeo das placas da máquina, e para a memória do sistema quando não cabem, que é mais lenta. A janela de contexto fica com o que sobra: um modelo achado com uma de 200K tokens pode carregar em uma mesa com 16K dela. O Orion mostra quanto ele tem.

## Quantos de uma vez

Uma conversa segura parte dos tokens por tick da máquina enquanto é respondida: um token para cada milhão de parâmetros do modelo, então 8.000 para o Ode e quatro milhões para o Big-Chungus. Quando a máquina não tem mais, a próxima pergunta espera, e quem perguntou primeiro vai primeiro. Mais placas, ou o mesmo modelo em uma segunda máquina, atendem mais gente.

## Se algo der errado

> [!PROBLEM] O agente não tem onde pensar.
> Nenhuma máquina da rede deste computador tem o modelo carregado. Carregue-o, ou escolha outro no alto da janela.

> [!PROBLEM] O agente perdeu a máquina dele.
> A máquina desligou, ou alguém descarregou o modelo no meio. Carregue-o de novo e pergunte outra vez.

> [!PROBLEM] Ele está esperando uma máquina com espaço.
> Outros estão sendo atendidos. A janela diz quantos estão na sua frente.

> [!SEE] jsagents:finding_models, jsagents:trying_harder
