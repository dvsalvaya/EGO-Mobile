# Decomposição de tarefas — Fase 11: Widgets

**Feature ID** `fase-11-widgets` · **Data** 20/11/2026 · **Estado** Rascunho de planejamento solicitado durante a revisão da [spec](spec.md).

A prioridade do botão do 4×2 e o desempate de atividades sem horário aguardam a decisão Q2. Ela afeta diretamente TASK-02 e a apresentação em TASK-05 e TASK-06. A aprovação de produto e a revisão técnica do [plano](plan.md) precedem a execução.

## Sumário

| ID | Tarefa | Status | Dependências |
|---|---|---|---|
| TASK-01 | Calcular os itens e a fração do dia | `PENDING` | Nenhuma |
| TASK-02 | Ordenar a lista e selecionar a próxima atividade | `PENDING` | TASK-01 |
| TASK-03 | Abrir o destino correto a partir do launcher | `PENDING` | Nenhuma |
| TASK-04 | Registrar conclusão rápida de hábito com segurança | `PENDING` | TASK-01 |
| TASK-05 | Publicar Hoje nos tamanhos compacto e expandido | `PENDING` | TASK-02, TASK-03, TASK-04 |
| TASK-06 | Publicar o Checklist com lista rolável | `PENDING` | TASK-02, TASK-03, TASK-04 |
| TASK-07 | Atualizar todas as instâncias após mudanças e troca de dia | `PENDING` | TASK-05, TASK-06 |
| TASK-08 | Verificar a fase em launcher e registrar evidências | `PENDING` | TASK-07 |

## Detalhamento

### TASK-01 — Calcular os itens e a fração do dia

- **Dependências** · Nenhuma
- **Referência** · AC-02, AC-07, AC-08 da [especificação](spec.md)
- **Componentes prováveis** · HabitCalendar, GetHomeSummaryUseCase e repositórios de hábitos, tarefas, cabelo e treino.

Construir o resumo completo para uma data de São Paulo, antes dos limites de exibição da Home. Manter a sessão e a quantidade de atrasadas em campos separados da lista contada.

- **Testes e validação** · Em teste JVM, reproduzir 2/4 com treino ativo, pausado e finalizado, depois 3/4 ao registrar a hidratação. Cobrir hábito pausado, arquivado, meta semanal sem previsão, tarefa sem prazo, mudança de semana e reagendamento.
- **Critério de conclusão** · Os totais derivam das ocorrências do dia, inclusive concluídas. Uma sessão como único registro resulta em dia vazio com atalho.

### TASK-02 — Ordenar a lista e selecionar a próxima atividade

- **Dependências** · TASK-01
- **Referência** · AC-01, AC-03, AC-08 da [especificação](spec.md)
- **Componentes prováveis** · Resumo diário e seleção da ação principal.

Ordenar pendentes com hora explícita, aplicar desempate estável aos demais e posicionar concluídos ao final. Manter a próxima atividade contada separada da ação exibida no 4×2.

- **Testes e validação** · Teste JVM com horários iguais, prazo apenas civil, dia concluído e sessão pausada. Exercitar a política que vier a ser confirmada em Q2 e restaurar a próxima ação ao encerrar a sessão.
- **Critério de conclusão** · A mesma entrada gera a mesma ordem nos formatos aplicáveis. O treino nunca altera a fração.

### TASK-03 — Abrir o destino correto a partir do launcher

- **Dependências** · Nenhuma
- **Referência** · AC-03, AC-05, AC-06, AC-07 da [especificação](spec.md)
- **Componentes prováveis** · MainActivity, NavigationState, AppNavigation e fluxos existentes de detalhes e criação.

Encaminhar abertura de Início, detalhes do hábito ou tarefa, Tarefas atrasadas, Nova tarefa, ocorrência capilar e sessão atual. Revalidar o ID e consumir a solicitação uma vez.

- **Testes e validação** · Instrumentado com processo frio, Activity aberta e recriação. Abrir duas tarefas distintas sucessivamente, salvar tarefa com ou sem prazo, cancelar criação, confirmar/cancelar/reagendar cuidado, abrir sessão pausada e tentar abrir item excluído.
- **Critério de conclusão** · Cada gesto chega ao registro esperado. Cancelar preserva os dados e abrir uma sessão mantém sua pausa.

### TASK-04 — Registrar conclusão rápida de hábito com segurança

- **Dependências** · TASK-01
- **Referência** · AC-04, AC-07, AC-08 da [especificação](spec.md)
- **Componentes prováveis** · Regra existente de conclusão de hábito, repositório de hábitos e entrada de ação do widget.

Usar a identidade do hábito e a data exibida no toque. Revalidar data, estado e elegibilidade semanal ao gravar. Propagar sucesso ou falha para a apresentação.

- **Testes e validação** · Unitário com relógio controlado e integração Room com dois comandos concorrentes para o mesmo hábito. Testar data vencida, hábito pausado, meta já atingida, falha de gravação e desfazer pelos detalhes.
- **Critério de conclusão** · Há uma única ocorrência persistida e visível no Histórico. Uma ação antiga jamais conclui o hábito do novo dia.

### TASK-05 — Publicar Hoje nos tamanhos compacto e expandido

- **Dependências** · TASK-02, TASK-03, TASK-04
- **Referência** · AC-01, AC-02, AC-03, AC-08, AC-09 da [especificação](spec.md)
- **Componentes prováveis** · Provider Hoje, manifesto, metadados, recursos de layout e textos acessíveis.

Registrar uma entrada Hoje. Adaptar o layout à área oferecida pelo launcher. No compacto, exibir anel e próximo item. No expandido, mostrar categoria e ação específica conforme Q2.

- **Testes e validação** · Teste com host Android ou launcher: adicionar, redimensionar nos dois sentidos, tocar no cartão e no botão, conferir estado carregando, vazio, completo e falha com Abrir EGO. Testar sessão como único registro.
- **Critério de conclusão** · Os dois formatos mostram o mesmo progresso e o toque executa a ação indicada. Redimensionar preserva a atividade e os dados.

### TASK-06 — Publicar o Checklist com lista rolável

- **Dependências** · TASK-02, TASK-03, TASK-04
- **Referência** · AC-01, AC-04, AC-05, AC-06, AC-08, AC-09 da [especificação](spec.md)
- **Componentes prováveis** · Provider Checklist, coleção de linhas do widget, cabeçalho e recursos acessíveis.

Exibir + Tarefa, pendentes e concluídos, treino e atrasadas em acessos separados. Diferenciar toque na linha do controle de conclusão rápida do hábito.

- **Testes e validação** · No host, montar lista com mais de cinco itens. Rolar até o último, abrir pelo ID após reordenação, acionar hábito, criar tarefa e conferir dia apenas com atrasadas.
- **Critério de conclusão** · Todas as linhas ficam alcançáveis. Concluídos têm marca e nome riscado. Abrir detalhes não altera a fração.

### TASK-07 — Atualizar todas as instâncias após mudanças e troca de dia

- **Dependências** · TASK-05, TASK-06
- **Referência** · AC-01, AC-02, AC-04, AC-05, AC-06, AC-07, AC-08, AC-10 da [especificação](spec.md)
- **Componentes prováveis** · Gravações confirmadas nos repositórios, atualização dos providers, relógio do produto e ciclo de vida das instâncias.

Após alterações no app ou widget, consultar os dados locais e publicar o resultado nas instâncias instaladas. Reconciliar ao mudar a data, recriar o processo ou receber nova oportunidade de atualização após suspensão.

- **Testes e validação** · Com dois widgets Hoje e um Checklist, concluir e desfazer, editar prazo e reagendar cabelo. Simular meia-noite e retorno após suspensão. Em modo avião, remover uma instância e conferir as restantes e o Histórico.
- **Critério de conclusão** · Lista, ações e contagens convergem com o banco. Uma atualização atrasada não sobrepõe a mais recente. Remover a última instância preserva registros.

### TASK-08 — Verificar a fase em launcher e registrar evidências

- **Dependências** · TASK-07
- **Referência** · AC-01 a AC-10 da [especificação](spec.md)
- **Componentes prováveis** · Launcher, emuladores ou dispositivos, suítes JVM/instrumentada e relatórios da fase.

Executar a matriz do plano. Registrar versão Android, launcher, largura, escala de fonte, estado dos dados e evidência por AC. Comparar os três formatos com a imagem e usar a regra corrigida de 2/4.

- **Testes e validação** · Executar os comandos de validação do plano e testar API 24 e versão de referência em launcher. Em 360/412 dp com fonte a 130%, usar nomes longos e TalkBack, verificar alvos de 48 × 48 dp, leitura da fração, foco e rolagem.
- **Critério de conclusão** · Cada AC tem resultado reproduzível. Lacunas de ambiente ficam identificadas, e o aceite global depende das verificações aplicáveis.

## Verificação por tarefa

Nas tarefas de implementação, registrar o teste que falha pelo comportamento esperado (RED), a menor mudança que o atende (GREEN) e a reexecução após refatoração. Para passar a `VERIFIED`, registrar os resultados frente ao critério de conclusão em `reports/TASK-XX.md` e atualizar o sumário. A TASK-08 reúne as evidências de integração e de uso real. A matriz por critério de aceite está no [plano](plan.md).
