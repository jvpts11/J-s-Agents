---
section: terminals
order: 40
icon: jsc:exa_personal_computer
---
# Autopilot, com algo a dizer

O Autopilot é o assistente da barra de tarefas do Frames 12 ([](jsc:frames_12)). Sozinho, ele muda configurações, arruma arquivos e abre programas, e para qualquer outra pergunta só responde o que sabe fazer. Já com o J's Agents instalado e um dos modelos dele ao alcance, quem responde o resto é esse modelo, no próprio painel do Autopilot, e o alto do painel diz qual é.

Você não precisa ligar nada. Ele só precisa do mesmo que qualquer agente, um modelo carregado numa máquina da rede e um provedor que responda por ele ([](jsagents:loading_models), [](jsagents:providers)), além do que o Autopilot já exige: o Frames 12, e um processador com um processador neural de 40 TOPS ou mais.

Ele responde em poucas frases e não faz nada no computador. Para isso, abra o programa do próprio agente. E cada pergunta é uma conversa nova, então ele não lembra da anterior.

Quem responde é o menor modelo ao alcance, ou o que você escrever em `autopilot`, no `config/jsagents-client.toml`, com o nome curto dele, como em `autopilot = "ode"`. Se escrever `"off"`, nenhum responde, e o Autopilot volta a ser como era.

> [!NOTE] O que você pergunta para ele vai para o seu provedor, como com qualquer agente. Já o que o Autopilot faz sozinho nunca sai do jogo.

> [!SEE] jsagents:chatting, jsagents:finding_models
