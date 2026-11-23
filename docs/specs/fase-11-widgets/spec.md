# Fase 11 — Widgets da tela inicial do Android

| Identificação | Valor |
|---|---|
| ID | `fase-11-widgets` |
| Status | `DRAFT` |
| Data da proposta | 20/11/2026 |
| Aprovação de produto | Pendente |

## 1. Problema e objetivo

Hoje é preciso abrir o EGO para consultar o dia ou registrar uma atividade. A proposta leva três interações à tela inicial do Android. O formato pequeno responde “quanto já fiz?”, o médio oferece a próxima ação e o grande permite escolher um item da lista. Os três consultam o mesmo dia e exibem a mesma contagem.

![Referência visual dos widgets Hoje 2×2, Hoje 4×2 e Checklist 4×4](referencia-visual.png)

A imagem registra a direção visual escolhida na conversa. Na revisão de 20/11/2026, o responsável pelo produto definiu que a sessão de treino aparece como atalho fora da contagem. Assim, a linha “Treino A” da imagem passa a ser um atalho “Continuar treino”, sem caixa de conclusão. Para os demais itens ilustrados, o anel mostra **2/4**.

## 2. Referências e decisões existentes

| Referência | Regra aplicável |
|---|---|
| [PRD, §§ 4, 6 e 7](../../01-PRD.md) | Uso local, frequência flexível, registro de execução real e histórico preservado. |
| [Fluxos, §§ 2–7 e 9](../../02-USER-FLOWS.md) | Conclusão rápida de hábito, prazo opcional de tarefa, retomada de sessão e registro de cuidado capilar. |
| [SDD, §§ 2, 4, 6 e 9–11](../../03-SDD.md) | Room como fonte de verdade, data civil em `America/Sao_Paulo`, erros visíveis, testes de domínio e de navegação. |
| [Roadmap, fases 3–8 e regras de execução](../../04-ROADMAP.md) | As quatro áreas e o resumo diário são dependências. A inclusão dos widgets no roadmap acompanha a aprovação desta evolução. |
| [Spec 9, § 8](../fase-9-ui-ux-identidade-visual/spec.md) | Cinco destinos atuais, prioridade para continuar uma sessão, distinção entre previsão diária e meta semanal, tema e acessibilidade. |
| [Spec 10, RF-05 a RF-07 e RF-10](../fase-10-estabilizacao/spec.md) | Pausa de treino, vencimento por data civil, limite semanal e reversão da conclusão de hábito. |

## 3. Escopo e limites

| Formato de referência | Conteúdo | Ação |
|---|---|---|
| **Hoje 2×2** | Título “Hoje”, anel com fração e nome do próximo item. | Tocar no cartão abre Início. |
| **Hoje 4×2** | Mesmo anel, categoria, nome da próxima atividade e um botão com verbo específico. | O botão atua no item exibido. Tocar no resumo abre Início. |
| **Checklist 4×4** | Cabeçalho “Hoje”, fração, “+ Tarefa” e lista com nome, categoria e estado. | Tocar na linha abre o item. Um controle próprio permite concluir rapidamente um hábito elegível. “+ Tarefa” abre o formulário existente. |

Proposta para o seletor do Android: duas entradas, **Hoje** e **Checklist**. Redimensionar Hoje alterna a apresentação compacta e a expandida conforme a área disponível. Os tamanhos em células são referências de desenho. A lista grande deve permitir alcançar os demais itens por rolagem quando exceder a altura disponível.

Ficam fora desta fase a agenda de treinos, os widgets individuais por módulo, notificações, configurações obrigatórias, novas métricas de consistência e alterações na Home ou na grade semanal. O verde-menta da referência é uma proposta de acento exclusiva dos widgets, para progresso, conclusão e ação principal.

## 4. Regras de negócio propostas

### 4.1 Como calcular a fração do dia

A fração significa **itens concluídos entre os itens do dia**. Cada item contribui com uma unidade. O total inclui pendentes e concluídos, inclusive os que estão fora da parte visível da lista. Uma conclusão move o item entre estados mantendo o denominador. Reagendar, excluir ou incluir uma atividade pode alterar o conjunto do dia.

| Área | Entra no conjunto do dia | Conta como concluído |
|---|---|---|
| Hábitos | Uma ocorrência por hábito previsto para a data, seguindo a previsão diária da Spec 9. Pausados e arquivados não geram pendências. Metas semanais sem dia previsto continuam disponíveis em Hábitos. | A ocorrência da data foi concluída. Desfazer no app corrige a fração. |
| Tarefas | Uma tarefa por ID com prazo civil hoje. Tarefas sem prazo ou com prazo futuro ficam em Tarefas. Vencidas anteriores têm indicação separada. | A tarefa do conjunto está concluída. |
| Cabelo | Cada ocorrência do cronograma com data prevista hoje, inclusive após reagendamento para hoje. | A execução da ocorrência foi registrada. Abrir o detalhe ou reagendar não registra execução. |
| Treinos | A sessão ativa ou pausada aparece como atalho independente, inclusive se atravessar a meia-noite. Um modelo salvo não gera atalho. | Treinos ficam fora do numerador e do denominador em todos os estados. Finalizar ou descartar a sessão retira o atalho. |

Dois hábitos previstos já concluídos, uma tarefa para hoje e uma hidratação prevista produzem **2/4**. Iniciar, pausar ou finalizar um treino mantém **2/4**. Registrar a hidratação altera a fração para **3/4**. A contagem descreve a lista de hoje e não alimenta as estatísticas do app.

### 4.2 Qual item aparece como próximo

1. Para selecionar a próxima atividade contada, ordenar primeiro as pendências de hoje com horário explícito, do mais cedo ao mais tarde. Exibir um horário apenas quando o dado de origem informa a hora.
2. Para pendências sem hora, a ordem confirmada é tarefas, hábitos e cuidados capilares previstos para o dia, nessa ordem. Dentro de cada grupo, usar a ordem estável da lista de origem. Trocar somente o tamanho do widget preserva o próximo item.
3. O checklist mostra os pendentes nessa mesma ordem e depois os concluídos, identificados por marca de seleção e título riscado. Tarefas vencidas antes de hoje ficam em um acesso separado “Tarefas atrasadas”, com quantidade, indicação textual e destaque de atraso. Esse acesso abre Tarefas e fica fora da fração.
4. O atalho de treino fica separado da lista no checklist. Para Hoje, o 4×2 deve priorizar “Continuar treino” enquanto houver sessão e voltar à próxima atividade ao encerrá-la. O 2×2 mantém a consulta de progresso e a próxima atividade contada.

## 5. Fluxos principais e alternativos

| Gesto ou situação | Resultado esperado |
|---|---|
| Adicionar ou redimensionar | Carregar os registros locais. Todas as instâncias convergem para o mesmo resumo. |
| “Marcar como feito” no 4×2 ou controle do hábito no checklist | Registrar uma ocorrência elegível para a data exibida. Atualizar fração, lista, próximo item e Histórico após a gravação. Desfazer continua disponível nos detalhes do hábito. |
| “Abrir tarefa” ou toque na linha de tarefa | Abrir os detalhes da tarefa correta. Concluir ou reagendar ali atualiza os widgets. |
| “Registrar” em Hidratação | Abrir a ocorrência capilar selecionada no fluxo existente. Confirmar registra a execução real. Voltar ou cancelar conserva o estado anterior. |
| “Continuar treino” | Abrir a sessão ativa ou pausada. A sessão pausada aguarda a ação de retomar. |
| “+ Tarefa” | Abrir o formulário, inclusive com o app fechado. Salvar com prazo para hoje acrescenta um item. Salvar sem prazo cria a tarefa na lista do app. Cancelar descarta o formulário. |
| Toque em item removido ou ação de ontem | Revalidar ID, data e estado. Atualizar o widget e oferecer o destino da área se o item deixou de existir. Nenhuma outra ocorrência recebe a ação. |

## 6. Estados, persistência e restrições

- **Dia vazio.** Mostrar “Nada previsto para hoje” no lugar de uma fração 0/0. Manter “+ Tarefa” no checklist e os atalhos aplicáveis a atrasadas e treino.
- **Dia concluído.** Mostrar, por exemplo, “5/5” e “Tudo feito por hoje”. O checklist conserva as linhas concluídas. A ação da próxima atividade desaparece. Uma sessão em andamento continua acessível pelo atalho de treino.
- **Falha e carregamento.** Distinguir espera, falha de leitura e ausência de atividades. Na falha, oferecer “Abrir EGO”. Falha de gravação mantém o item pendente e indica que o registro falhou.
- **Atualização.** Recalcular após gravação no app ou widget, virada de data civil e recriação do widget. Na primeira atualização permitida pelo Android após suspensão, mostrar a data vigente. Toques repetidos ou simultâneos sobre a mesma ocorrência produzem uma única conclusão.
- **Dados e privacidade.** O widget expõe nomes de atividades no launcher por escolha de quem o adicionou. Ler e gravar pelos mesmos repositórios e regras do app. Os dados ficam no dispositivo. Remover um widget remove apenas a instância.
- **Compatibilidade e leitura.** Manter API mínima 24. Escolher o mecanismo Android no plano técnico após verificar a compatibilidade do projeto. Ao reduzir o espaço, abreviar rótulos secundários antes de comprometer a ação principal. Usar alvos de toque de 48 × 48 dp, estado textual e descrição acessível da fração, por exemplo “2 de 5 atividades concluídas hoje”.

## 7. Critérios de aceite propostos

| ID | Verificação observável |
|---|---|
| AC-01 | Adicionar Hoje e Checklist no launcher, testar os três formatos da referência e redimensionar Hoje. As instâncias exibem a mesma fração e preservam os dados. |
| AC-02 | Reproduzir o exemplo da seção 4.1. Confirmar 2/4 antes, durante e depois do treino e 3/4 após registrar a hidratação. Com apenas uma sessão pausada no dia, exibir o atalho e o estado vazio, sem 0/0. |
| AC-03 | Com uma sessão pausada e duas tarefas de hoje, “Continuar treino” reabre a mesma sessão pausada. Após finalizá-la, o próximo item segue a seção 4.2. |
| AC-04 | Tocar duas vezes para concluir o mesmo hábito e repetir com duas instâncias. O Histórico contém uma ocorrência. Desfazer no app atualiza ambas e respeita a meta semanal. |
| AC-05 | Registrar, cancelar e reagendar a hidratação em cenários separados. Apenas o registro confirmado cria execução. Reagendar para amanhã retira a ocorrência da lista de hoje. |
| AC-06 | Com o app fechado, abrir a tarefa correta e testar “+ Tarefa” com prazo hoje, sem prazo e cancelamento. Conferir os resultados da seção 5 e a persistência após reabertura. |
| AC-07 | Atravessar a meia-noite de São Paulo com tarefa pendente, widget desatualizado e hábito semanal. Validar a transição hoje/atrasada, a troca de semana e a rejeição de ação obsoleta. |
| AC-08 | Verificar dia vazio, dia totalmente concluído, dia com apenas atrasadas, falha de leitura e falha de gravação. Cada situação tem o resultado descrito nas seções 4 e 6. |
| AC-09 | Com mais de cinco itens, acessar o último por rolagem. Em 360 e 412 dp e fonte a 130%, conferir no launcher nomes longos, texto, alvos e ausência de sobreposição. Com TalkBack, identificar progresso, categoria, estado e ação. |
| AC-10 | Em modo avião, realizar uma conclusão, recriar o processo e remover uma das instâncias. Conferir histórico e demais widgets. Registrar evidências dos três formatos em launcher e compatibilidade com API 24 no relatório da fase. |

## 8. Questões para aprovação

| ID | Decisão de produto | Impacto |
|---|---|---|
| Q1 | Resolvida pelo responsável pelo produto em 20/11/2026. Mostrar a sessão como atalho fora da contagem. | Regra incorporada nas seções 1, 4, 6 e 7. |
| Q2 | Resolvida pelo responsável pelo produto. O botão prioriza “Continuar treino” durante sessão ativa ou pausada. Sem horário, a ordem é tarefas, hábitos e cabelo previsto para o dia. | Define a ação em destaque e o desempate entre atividades. |

Q2 foi confirmada pelo responsável pelo produto. A decomposição em `tasks.md` e a revisão de `plan.md` seguem o [fluxo das specs](../README.md) após aprovação do escopo e do aceite.
