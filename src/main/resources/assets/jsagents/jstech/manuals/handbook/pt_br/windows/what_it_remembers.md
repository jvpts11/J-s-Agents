---
section: windows
order: 18
icon: minecraft:cobweb
---
# Do que ele se lembra

Um agente segura da conversa o que couber na janela de contexto dele, e o que enche essa janela é o que o próprio agente escreve. Os arquivos que ele lê e o que você diz não gastam nada dela. A barra no alto à direita, ou no pé de um terminal, mostra quanto já está cheio.

Quando a janela está quase cheia, a conversa é compactada: o agente anota numa página o que precisa para continuar, e larga o resto. Isso acontece sozinho, até no meio do trabalho, que continua dali. Com `/compact` você faz isso na hora que quiser.

O que fica vem separado: as suas próprias palavras, começando pelas mais novas, e as anotações do agente sobre todo o resto.

Uma conversa que você abre de novo volta com tudo o que foi dito e feito nela, mas sem o que o agente pensou no caminho, que não fica guardado em lugar nenhum. Por isso a barra mostra menos do que mostrava antes.

## O que isso custa para ele

Ninguém é espremido numa página e sai inteiro. A cada vez:

- ele guarda menos das suas palavras, e as anotações ficam mais curtas;
- ele diz coisas mais bobas enquanto trabalha, e no Brent Code dá para ver isso na cara do Blot;
- de tantas em tantas vezes ele se esforça um nível a menos, comanda um ajudante a menos, e ninguém mais confere o trabalho dele.

Table: Quantas compactações até ele ficar mais lento das ideias

| Tamanho do modelo | Vezes |
| --- | --- |
| Pequeno, Médio | A cada uma |
| Grande | A cada duas |
| Gigante | A cada três |

Os tamanhos são os de [](jsagents:trying_harder). Um modelo carregado com uma janela maior é compactado menos vezes ([](jsagents:loading_models)), e é isso que a memória de uma máquina grande compra num trabalho comprido.

`/clear` devolve tudo: o agente começa de cabeça limpa, sem saber nada do que foi dito. Na janela, use Limpar a cabeça no menu embaixo da caixa, ou Limpar na faixa em cima da conversa do Orion. A conversa antiga continua na lista, tão gasta quanto estava.

> [!NOTE] Para um trabalho maior do que uma conversa, peça para o agente manter um arquivo de anotações na pasta dele. Arquivo não se esquece.

> [!DEFINE] Blot
> A gota de tinta do Brent Code. Já viu coisas, até oito vezes.

> [!SEE] jsagents:brent_code, jsagents:loading_models
