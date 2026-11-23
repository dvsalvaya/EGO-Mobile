# Decomposição de tarefas — Fase 12: Exercícios

**Feature ID** `fase-12-exercicios` · **Data** 21/11/2026 · **Estado** Planejamento da [spec](spec.md), sujeito à revisão do [plano](plan.md).

## Como executar uma tarefa

Selecionar uma tarefa com as dependências verificadas. Ler os critérios indicados na spec e começar pelos componentes listados. Implementar o comportamento descrito e usar o cenário de validação como definição de pronto. Para mudanças de comportamento, seguir RED → GREEN → REFACTOR. Registrar comando, resultado e evidência em `reports/TASK-NN.md` na execução. Alterar o status para `VERIFIED` somente após verificar o aceite da tarefa. A ordem numérica abaixo é uma sequência válida.

## Sumário

| ID | Tarefa | Status | Dependências |
|---|---|---|---|
| TASK-01 | Modelar a série realizada | `PENDING` | Nenhuma |
| TASK-02 | Interpretar a meta de reps do modelo | `PENDING` | Nenhuma |
| TASK-03 | Adicionar a tabela e a migração seletiva | `PENDING` | TASK-01 |
| TASK-04 | Provar a preservação dos dados v8 | `PENDING` | TASK-03 |
| TASK-05 | Ler exercícios com séries ordenadas | `PENDING` | TASK-01, TASK-03 |
| TASK-06 | Criar exercício com séries pendentes | `PENDING` | TASK-02, TASK-05 |
| TASK-07 | Iniciar por modelo em uma transação | `PENDING` | TASK-06 |
| TASK-08 | Persistir a edição de uma linha | `PENDING` | TASK-05 |
| TASK-09 | Persistir marcar e desmarcar | `PENDING` | TASK-08 |
| TASK-10 | Acrescentar série a um exercício | `PENDING` | TASK-06 |
| TASK-11 | Remover uma série pelo ID | `PENDING` | TASK-05 |
| TASK-12 | Proteger a finalização no repositório | `PENDING` | TASK-09 |
| TASK-13 | Expor somente as execuções no histórico | `PENDING` | TASK-05, TASK-12 |
| TASK-14 | Usar a maior carga realizada | `PENDING` | TASK-13 |
| TASK-15 | Conectar comandos da sessão ao ViewModel | `PENDING` | TASK-08, TASK-09, TASK-10, TASK-11, TASK-12 |
| TASK-16 | Construir a linha editável em Compose | `PENDING` | TASK-01 |
| TASK-17 | Renderizar os cartões da referência | `PENDING` | TASK-15, TASK-16 |
| TASK-18 | Ligar inclusão, edição e remoção na tela | `PENDING` | TASK-17 |
| TASK-19 | Atualizar o diálogo de finalizar | `VERIFIED` | TASK-17 |
| TASK-20 | Validar retomada e regressões do fluxo | `PENDING` | TASK-07, TASK-13, TASK-14, TASK-18, TASK-19 |
| TASK-21 | Conferir layout e acessibilidade | `VERIFIED` | TASK-18, TASK-19 |
| TASK-22 | Verificar a fase e reunir evidências | `PENDING` | TASK-04, TASK-20, TASK-21 |

## Detalhamento

### TASK-01 — Modelar a série realizada

- **Dependências** · Nenhuma
- **Referência** · AC-03 da [spec](spec.md)
- **Componentes prováveis** · WorkoutExercise, novo modelo de série, WorkoutDomainTest
- **Objetivo** · Representar identidade, ordem, carga opcional, reps e conclusão. Isolar a regra para editar valores e definir o check.
- **Teste e critério de conclusão** · Marcar 12 reps sem carga, corrigir 12→8, apagar e desmarcar. Exercitar zero, carga negativa e não finita. A série concluída sempre tem reps positivas.

### TASK-02 — Interpretar a meta de reps do modelo

- **Dependências** · Nenhuma
- **Referência** · AC-02 da [spec](spec.md)
- **Componentes prováveis** · WorkoutTemplate, WorkoutTemplatesAndStats, WorkoutTemplateDomainTest
- **Objetivo** · Preservar a entrada de meta fixa ou faixa no editor. Extrair a interpretação que fornece reps iniciais e dica sem alterar o texto salvo.
- **Teste e critério de conclusão** · Salvar e reabrir metas 10, 8–12, 8-12 e em branco. Somente a meta fixa preenche reps. Uma prescrição antiga textual continua legível.

### TASK-03 — Adicionar a tabela e a migração seletiva

- **Dependências** · TASK-01
- **Referência** · AC-08 da [spec](spec.md)
- **Componentes prováveis** · EgoDatabase, EgoDatabaseProvider, entidades Room, app/schemas
- **Objetivo** · Registrar entidade e FK com cascata, índice único de posição por exercício e migração 8→9. Limpar exclusivamente exercícios de sessão e sessões legadas.
- **Teste e critério de conclusão** · Compilar Room e conferir schema exportado. Abrir instalação limpa e base v8 migrada. Comparar colunas, FK e índices nos dois caminhos.

### TASK-04 — Provar a preservação dos dados v8

- **Dependências** · TASK-03
- **Referência** · AC-08 da [spec](spec.md)
- **Componentes prováveis** · WorkoutTemplateMigrationTest, assets de schemas de androidTest
- **Objetivo** · Preparar fixture v8 com sessões em estados distintos, exercícios, modelo com faixa e sentinelas nas tabelas das demais áreas. Executar a migração registrada.
- **Teste e critério de conclusão** · Conferir zero sessões/exercícios legados e comparar IDs e valores das demais tabelas antes/depois. Verificar integridade de FKs.

### TASK-05 — Ler exercícios com séries ordenadas

- **Dependências** · TASK-01, TASK-03
- **Referência** · AC-04 da [spec](spec.md)
- **Componentes prováveis** · WorkoutSessionWithExercises, WorkoutDao, WorkoutMapper
- **Objetivo** · Estender a leitura transacional existente e mapear as séries por exercício na ordem persistida. Manter assinaturas dos leitores públicos sempre que possível.
- **Teste e critério de conclusão** · Inserir duas sessões com exercícios de mesmo nome e posições fora da ordem de inserção. Consultar por ID e observar a ativa. Cada linha retorna uma vez no exercício correto.

### TASK-06 — Criar exercício com séries pendentes

- **Dependências** · TASK-02, TASK-05
- **Referência** · AC-02 da [spec](spec.md)
- **Componentes prováveis** · WorkoutDao, WorkoutRepositoryImpl.addExercise, AddExerciseDialog
- **Objetivo** · Reaproveitar o fluxo manual para inserir exercício e quantidade solicitada de linhas na mesma transação. Aplicar os valores iniciais a cada linha.
- **Teste e critério de conclusão** · Adicionar três séries e observar três IDs distintos, todos pendentes. Forçar falha na inserção de linhas e conferir rollback do exercício.

### TASK-07 — Iniciar por modelo em uma transação

- **Dependências** · TASK-06
- **Referência** · AC-02, AC-08 da [spec](spec.md)
- **Componentes prováveis** · WorkoutTemplateRepositoryImpl.applyTemplate, WorkoutRepositoryImpl.startSession, WorkoutDao
- **Objetivo** · Compartilhar a verificação transacional de sessão ativa entre início livre e por modelo. Criar título, exercícios ordenados e séries de uma vez. Preservar notas e prescrição.
- **Teste e critério de conclusão** · Aplicar modelo migrado com meta fixa e faixa. Repetir início, inclusive com sessão livre vazia existente. Simular falha no segundo exercício e conferir ausência de cópia parcial.

### TASK-08 — Persistir a edição de uma linha

- **Dependências** · TASK-05
- **Referência** · AC-03, AC-04 da [spec](spec.md)
- **Componentes prováveis** · WorkoutRepository, WorkoutRepositoryImpl, WorkoutDao
- **Objetivo** · Atualizar apenas a série identificada. Validar carga e reps, tratando zero como pendência. Atualizar valor e eventual perda do check em uma operação.
- **Teste e critério de conclusão** · Corrigir uma linha marcada durante pausa e depois esvaziar reps. Reconsultar no banco. Linha vizinha permanece igual. Sessão terminal rejeita escrita.

### TASK-09 — Persistir marcar e desmarcar

- **Dependências** · TASK-08
- **Referência** · AC-03, AC-04 da [spec](spec.md)
- **Componentes prováveis** · WorkoutDao, WorkoutRepositoryImpl, testes do repositório
- **Objetivo** · Receber ID e estado desejado e revalidar as reps armazenadas. Aceitar ações durante treino ativo ou pausado.
- **Teste e critério de conclusão** · Enviar marcar duas vezes, desmarcar duas vezes e marcar fora de ordem. Com reps vazias o banco conserva o estado pendente.

### TASK-10 — Acrescentar série a um exercício

- **Dependências** · TASK-06
- **Referência** · AC-05 da [spec](spec.md)
- **Componentes prováveis** · WorkoutRepositoryImpl, WorkoutDao
- **Objetivo** · Inserir ao final com os valores da última linha e check desligado. Executar leitura e inserção juntas. Aceitar exercício sem linhas.
- **Teste e critério de conclusão** · Após 42,5 kg × 8 marcada, adicionar e conferir novo ID, mesma carga e reps, estado pendente e ordem estável.

### TASK-11 — Remover uma série pelo ID

- **Dependências** · TASK-05
- **Referência** · AC-05 da [spec](spec.md)
- **Componentes prováveis** · WorkoutDao, WorkoutRepositoryImpl
- **Objetivo** · Excluir somente a linha da sessão editável. Derivar a contagem e a numeração visível das linhas restantes.
- **Teste e critério de conclusão** · Excluir a linha do meio e a última disponível. Conferir os IDs, checks e valores sobreviventes e o total zero no exercício vazio.

### TASK-12 — Proteger a finalização no repositório

- **Dependências** · TASK-09
- **Referência** · AC-06 da [spec](spec.md)
- **Componentes prováveis** · WorkoutDao, WorkoutRepositoryImpl.completeSession, WorkoutRepositoryTest
- **Objetivo** · Na mesma transação, confirmar sessão editável e pelo menos uma série marcada antes de gravar término. Preservar o cálculo de duração em pausa.
- **Teste e critério de conclusão** · 0/0 e 0/3 continuam ativos. Com 2/3 em pausa finalizar, repetir a chamada e conferir uma sessão e o mesmo horário de término.

### TASK-13 — Expor somente as execuções no histórico

- **Dependências** · TASK-05, TASK-12
- **Referência** · AC-07 da [spec](spec.md)
- **Componentes prováveis** · WorkoutMapper, WorkoutRepositoryImpl.getCompletedSessions, WorkoutHistoryView, GetConsolidatedHistoryUseCase
- **Objetivo** · Aplicar a projeção de concluídas e apresentar cada linha com carga quando informada e reps. Conferir também contagem de exercícios do resumo.
- **Teste e critério de conclusão** · Executar AC-07 e abrir os dois históricos. Aparecem somente o supino e duas séries, inclusive a adicionada, sem rótulo de origem ou valores previstos.

### TASK-14 — Usar a maior carga realizada

- **Dependências** · TASK-13
- **Referência** · AC-07 da [spec](spec.md)
- **Componentes prováveis** · GetWorkoutStatisticsUseCase, GetWorkoutStatisticsUseCaseTest
- **Objetivo** · Trocar a leitura da carga agregada pela maior carga positiva realizada por exercício na sessão. Preservar agrupamento por nome, duração média e contagem de sessões.
- **Teste e critério de conclusão** · Com 40 e 42,5 concluídas e 60 pendente, o ponto vale 42,5. Duas execuções do exercício no treino contam uma sessão. Sem carga, nenhum ponto de carga.

### TASK-15 — Conectar comandos da sessão ao ViewModel

- **Dependências** · TASK-08, TASK-09, TASK-10, TASK-11, TASK-12
- **Referência** · AC-03, AC-04, AC-05, AC-06 da [spec](spec.md)
- **Componentes prováveis** · WorkoutViewModel, WorkoutUiState, WorkoutViewModelTest
- **Objetivo** · Expor ações por ID e contagem de concluídas/total para o diálogo. Ordenar edição e ação subsequente sobre a mesma linha. Propagar erro recuperável e conservar timer existente.
- **Teste e critério de conclusão** · Enviar edição seguida imediatamente de marcar e finalizar. Simular escrita falha e repetição. O estado confirmado acompanha Room e o cronômetro pausado permanece parado.

### TASK-16 — Construir a linha editável em Compose

- **Dependências** · TASK-01
- **Referência** · AC-01, AC-03 da [spec](spec.md)
- **Componentes prováveis** · Componente de linha no pacote workouts/components, testes Compose
- **Objetivo** · Renderizar número, carga, reps, dica de faixa e check com callbacks. Tratar vírgula decimal e rascunho intermediário. Expor estado e nomes acessíveis.
- **Teste e critério de conclusão** · Digitar 12,5 sem perder a vírgula durante recomposição. Rejeitar reps fracionárias. Verificar foco, descrição da série e ações do check com e sem reps válidas.

### TASK-17 — Renderizar os cartões da referência

- **Dependências** · TASK-15, TASK-16
- **Referência** · AC-01, AC-02, AC-04 da [spec](spec.md)
- **Componentes prováveis** · ActiveWorkoutView, WorkoutScreen
- **Objetivo** · Substituir a linha agregada pela lista de séries, ligar callbacks e destacar a primeira pendente. Preservar estado vazio, cronômetro, menu e botão fixo. Abrir outro exercício sem exigir ordem.
- **Teste e critério de conclusão** · Montar AC-01, expandir remada e marcar antes do supino. Rolar e voltar sem trocar valores entre linhas. Entrar por modelo e conferir dica de faixa.

### TASK-18 — Ligar inclusão, edição e remoção na tela

- **Dependências** · TASK-17
- **Referência** · AC-05 da [spec](spec.md)
- **Componentes prováveis** · ActiveWorkoutView, AddExerciseDialog, WorkoutViewModel.updateExercise
- **Objetivo** · Expor adicionar/remover série no cartão e confirmar remoção da concluída. Preservar edição de nome/notas e o fluxo de remover exercício. Impedir que editar metadados sobrescreva séries.
- **Teste e critério de conclusão** · Acrescentar quarta série, editar o nome, cancelar e depois confirmar remoção. Verificar os valores e as quantidades após cada ação.

### TASK-19 — Atualizar o diálogo de finalizar

- **Dependências** · TASK-17
- **Referência** · AC-06 da [spec](spec.md)
- **Componentes prováveis** · ActiveWorkoutView, WorkoutScreenTest
- **Objetivo** · Exibir concluídas/total ao finalizar. Com zero, oferecer continuar ou chamar o descarte com confirmação. Com execução, permitir confirmar ou voltar.
- **Teste e critério de conclusão** · Testar cancelar com 2/3, confirmar em pausa, continuar com 0/0 e descartar com 0/3. Conferir destino e ausência de histórico para descarte.

### TASK-20 — Validar retomada e regressões do fluxo

- **Dependências** · TASK-07, TASK-13, TASK-14, TASK-18, TASK-19
- **Referência** · AC-02, AC-03, AC-04, AC-05, AC-06, AC-07 da [spec](spec.md)
- **Componentes prováveis** · WorkoutRegressionTest, WorkoutScreenTest, HomeHistoryConsistencyTest
- **Objetivo** · Atualizar fixtures que precisam de uma série realizada. Exercitar treino livre e por modelo pelo fluxo normal, pausa e retorno por Treinos. Testar offline.
- **Teste e critério de conclusão** · Persistir o exemplo do supino, girar, sair, encerrar o processo e reabrir. Conferir valores e checks antes de finalizar. Validar que o resumo e o histórico refletem a única sessão concluída.

### TASK-21 — Conferir layout e acessibilidade

- **Dependências** · TASK-18, TASK-19
- **Referência** · AC-01 da [spec](spec.md)
- **Componentes prováveis** · ActiveWorkoutView, testes Compose, imagem de referência
- **Objetivo** · Comparar captura com a tela 09, incluindo estado de duas séries concluídas e terceira pendente. Ajustar apenas divergências dessa tela.
- **Teste e critério de conclusão** · Registrar capturas 390 × 844 e 360 dp a 130%. Conferir com teclado aberto e TalkBack a última linha, carga, reps, estado e botão de finalizar.

### TASK-22 — Verificar a fase e reunir evidências

- **Dependências** · TASK-04, TASK-20, TASK-21
- **Referência** · AC-01, AC-02, AC-03, AC-04, AC-05, AC-06, AC-07, AC-08 da [spec](spec.md)
- **Componentes prováveis** · Relatórios da fase e suites indicadas no plano
- **Objetivo** · Cruzar cada critério com resultados observados. Executar testes JVM, instrumentados, lint e montagem do APK. Registrar ambiente e eventuais bloqueios.
- **Teste e critério de conclusão** · Cada AC tem teste ou evidência manual identificável. Registrar comandos e resultados reais. Somente promover a fase quando todos os critérios aplicáveis forem verificados.

## Cobertura

| Critério | Tarefas |
|---|---|
| AC-01 | TASK-16, TASK-17, TASK-21, TASK-22 |
| AC-02 | TASK-02, TASK-06, TASK-07, TASK-17, TASK-20, TASK-22 |
| AC-03 | TASK-01, TASK-08, TASK-09, TASK-15, TASK-16, TASK-20, TASK-22 |
| AC-04 | TASK-05, TASK-08, TASK-09, TASK-15, TASK-17, TASK-20, TASK-22 |
| AC-05 | TASK-10, TASK-11, TASK-15, TASK-18, TASK-20, TASK-22 |
| AC-06 | TASK-12, TASK-15, TASK-19, TASK-20, TASK-22 |
| AC-07 | TASK-13, TASK-14, TASK-20, TASK-22 |
| AC-08 | TASK-03, TASK-04, TASK-07, TASK-22 |
