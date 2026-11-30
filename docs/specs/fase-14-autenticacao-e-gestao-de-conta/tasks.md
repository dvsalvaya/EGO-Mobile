# Decomposição de tarefas — Fase 14 · Authentication & Account Management

**Status geral DRAFT.** Todas as caixas estão PENDING. A execução começa somente após aprovação explícita de spec.md e plan.md. Os IDs AC remetem às linhas RF de mesmo número em spec.md. Cada tarefa abaixo indica dependências diretas, fronteira de edição e prova de conclusão.

Para cada mudança de comportamento registrar RED executado com falha pela regra esperada, GREEN com implementação mínima e REFACTOR com suíte verde. Falhas de compilação/ambiente não contam como RED. Para itens exclusivamente operacionais, anexar a evidência de inspeção indicada. Evoluir PENDING → IN_PROGRESS → VERIFIED ou BLOCKED, anotando resultado e dependências no relatório de verificação previsto pelo repositório.

## Fase 1 · Auditoria e fundação (2)

- [ ] **TASK-01 · Congelar baseline** (dep. aprovação; AC01, AC09). Revisar PRD/SDD, schema e diff desde esta auditoria, executar suites existentes e registrar versão, contagens da fixture v9, relações, nome, meta e cenário com widget. Aceite: baseline reproduzível e falhas preexistentes identificadas antes do primeiro RED.
- [ ] **TASK-02 · Fixar contratos** (dep. 01; AC02–07, AC10–15). Em domain/model e domain/repository definir operações, estados ortogonais, erros e fake controlável. Testar falha temporária, credencial inválida e callbacks fora de ordem. Aceite: contratos/fake sem SDK Android/Firebase no domínio.

## Fase 2 · Identidade (2)

- [ ] **TASK-03 · Criar perfis e seleção local** (dep. 02; AC01, AC07, AC09). Em data/local preparar parte de identidade da próxima migração Room, DAO e schema. Testar convidado único offline, UID único em chamadas concorrentes e UID novo com mesmo e-mail. Integrar a migração completa com 05 antes de distribuir.
- [ ] **TASK-04 · Implementar barreira de geração** (dep. 03; AC07, AC09, AC12). Coordenador e DI em EgoApplication. Com fakes, atrasar operações de A até B entrar, matar processo durante seleção e iniciar por receiver. Aceite: acesso neutro durante resolução e zero commits/emissões atrasadas.

## Fase 3 · Isolamento e transferência (7)

- [ ] **TASK-05 · Migrar as cinco raízes** (dep. 03; AC01, AC08, AC09). EgoDatabase, entidades, índices e schemas. MigrationTestHelper com as 11 tabelas preenchidas, cadeia antiga suportada e v9→nova. Comparar conteúdo e IDs, verificar FKs, reinício e rollback em falha. Um responsável integra o schema desta fase.
- [ ] **TASK-06 · Importar preferências** (dep. 05; AC01, AC08, AC09). HomeScreen, HistoryGoalPreferences e DAO de perfil. Testar meta 0, valor ausente, nome vazio, crash entre commit e remoção das chaves. Aceite: nome/meta lidos e editados só no perfil correto; repetição nunca sobrescreve edição.
- [ ] **TASK-07 · Isolar hábitos e tarefas** (dep. 04, 05; AC01, AC09). HabitDao, HabitOccurrenceDao, TaskDao e respectivos repositórios. Testar A/B em listas, ações por ID, períodos, planos e conclusão do mesmo dia. Aceite: nenhuma escrita, contagem ou ocorrência cruzada.
- [ ] **TASK-08 · Isolar treino e modelos** (dep. 04, 05; AC08, AC09). WorkoutDao, TrainingModelDao, TrainingModelExerciseDao e repositórios. Testar pai alheio em cópia/edição, série por ID e sessão pausada. Provar isolamento em modelos, carga, histórico e estatísticas.
- [ ] **TASK-09 · Isolar capilar e vigência** (dep. 04, 05; AC08, AC09). HaircareDao e repositório. Testar consulta por data/ID, MAX(id) com B mais recente, ocorrência remarcada e detalhe arquivado. Mesma execução preserva ordem e datas legadas.
- [ ] **TASK-10 · Efetivar transferência confirmada** (dep. 06–09; AC03, AC08, AC10). Caso de uso e transação, arquivo histórico e resolução dos conflitos. Testar prévia vencida, recusa, escolha de vigência em cada categoria, nomes iguais, meta divergente, dois cliques, queda pré/pós-commit e troca de UID. Comparar contagens e consultar detalhes arquivados sem conclusão fictícia.
- [ ] **TASK-11 · Fechar caminhos agregados e externos** (dep. 06–09; AC01, AC09, AC10). Factories, Home, Histórico, casos de uso agregados, WidgetRepository, providers, service, receiver e observador. Testar gatilho de data, lista já renderizada, navegação e clique obsoleto após troca. Aceite: tela e launcher exibem apenas o novo perfil, inclusive após cold start.

## Fase 4 · Firebase Authentication (3)

- [ ] **TASK-12 · Configurar adaptador e ambiente** (dep. 02; AC02–06, AC15). Catálogo Gradle, build raiz/app e configuração por variante. Registrar plano sem billing, pacote, fingerprints, políticas e providers. Smoke no Auth Emulator sem segredos reais. Build release não aceita endpoint de teste nem inclui dependências comerciais.
- [ ] **TASK-13 · Senha, verificação e reset** (dep. 12; AC02–04, AC06). FirebaseAuthRepository, fake e testes do emulador. Cobrir cadastro com envio falho, link usado/expirado, reload, senha incorreta, timeout, cota e duplicata. Respostas públicas indistinguíveis onde houver risco de enumeração.
- [ ] **TASK-14 · Google via Credential Manager** (dep. 12; AC05). Adaptador Android e ponte de credenciais. Testar cancelamento, tipo inválido, ausência de conta autorizada e credencial simulada. Smoke com conta de teste no Spark em dispositivo compatível confirma Web client ID, assinatura e UID.

## Fase 5 · Sessões (2)

- [ ] **TASK-15 · Conciliar sessão no boot e na reconexão** (dep. 04, 11, 13, 14; AC04, AC05, AC07, AC12). Coordenador/adapter. Testar boot offline válido, cache sem SDK, sessão desabilitada/revogada online e timeout. Aceite: queda de rede não altera identidade; invalidação confirmada bloqueia acesso.
- [ ] **TASK-16 · Tornar saída e troca recuperáveis** (dep. 15; AC07, AC09, AC10). Coordenador, Credential Manager e escopos das features. Simular morte antes/depois de signOut, clearCredentialState falho, retorno de A e tentativa de B. Confirmar contagens, geração e ausência de replay.

## Fase 6 · Interface (2)

- [ ] **TASK-17 · Abrir Conta nas Configurações** (dep. 13–16; AC01–07, AC10, AC12). feature/account, Home, AppNavigation e NavigationState. Compose cobre primeira abertura, entrar/criar/recuperar, progresso, reenvio, offline, sair, voltar, rotação e troca durante diálogo. Conferir destino principal e que campos sensíveis não são restaurados.
- [ ] **TASK-18 · Apresentar prévia e conflitos** (dep. 10, 17; AC03, AC08, AC09). Tela secundária de transferência e detalhes nos históricos de treino/capilar. Testar aceitar, adiar, retomar e escolher cada vigente. Validar TalkBack, fonte ampliada, foco, contraste e que os totais apresentados batem com o commit.

## Fase 7 · Segurança, privacidade e ciclo de vida (5)

- [ ] **TASK-19 · Alterar perfil e senha** (dep. 13, 14, 17; AC13, AC14). Adaptador e formulário de perfil. Testar remoção de nome, nova senha rejeitada, reautenticação expirada e novo endereço só após verificação; Google-only mostra titularidade do provedor. UID e dados permanecem estáveis.
- [ ] **TASK-20 · Vincular provedores** (dep. 19; AC15). Adaptador e área Métodos. Provar no fake, emulador e smoke Spark as duas direções com proteção contra enumeração, prova do titular, colisão, e-mail igual não verificado e interrupção entre etapas. Aceite: ambos chegam ao mesmo UID por vínculo comprovado e nenhum UID alheio recebe dados.
- [ ] **TASK-21 · Exportar snapshot do perfil** (dep. 06–09, 17; AC09, AC17). Caso de uso, adaptador SAF e ação da conta/convidado. Verificar JSON por parsing e integridade pai/filho, 11 tabelas, metadados permitidos, volume, cancelamento, sem espaço e troca concorrente. Validar limpeza dos temporários.
- [ ] **TASK-22 · Excluir e reconciliar** (dep. 10, 16, 19, 21; AC09–11). Caso de uso, registro de operação, UI e adaptador. Injetar morte/timeout antes e depois da exclusão remota, falha de purga, pedido duplicado e sessão trocada. Verificar por UID no emulador e no Room; pendência ambígua nunca produz mensagem de sucesso.
- [ ] **TASK-23 · Preparar privacidade e atendimento manual** (dep. 12, 17; AC11, AC16). Política offline/pública, página externa, contato, procedimento do operador e declarações Play. Exercitar um pedido válido sem app e um sem prova de titularidade, inclusive relato sobre outro aparelho. Aceite: URLs públicas, responsável/prazos definidos e política/Data Safety conferidas com a build final. Publicação externa sujeita à autorização do proprietário.

## Fase 8 · QA e liberação (3)

- [ ] **TASK-24 · Auditar superfície de segurança e custo** (dep. 20–23; AC02–07, AC10–16). Manifest mesclado, backup/D2D, rede, componentes, logs, APK, dependências transitivas e console Spark. Testar restauração, intent inválido e limite simulado. Registrar achados e evidência de zero faturamento.
- [ ] **TASK-25 · Executar regressão integrada** (dep. 18, 20–23; AC01–17). Instalação limpa e upgrade com dados; convidado→A→B→A, migração recusada/aceita, rotação/morte, launcher, offline, exportação e exclusão. Rodar testDebugUnitTest, connectedDebugAndroidTest e assembleRelease com configuração de validação. Registrar variante, API, fixtures e resultados, incluindo suites legadas.
- [ ] **TASK-26 · Verificar aceite e decisão de release** (dep. 24, 25; AC01–17). Vincular evidência de cada AC, resultados no emulador/dispositivo/Spark, regressões e atendimento manual. Só propor VERIFIED após sanar bloqueios, conferir revisão do controlador e obter aceite do proprietário.

## Checkpoints e paralelismo

- Fundação: 01–04 fixam contrato, schema inicial e autoridade da sessão. 12 pode seguir após 02 em paralelo à persistência.
- Isolamento: 06, 07, 08 e 09 podem avançar em paralelo após seus pré-requisitos; concentrar todas as alterações de versão, migração, DAO de perfis e schema exportado em um integrador. 10 e 11 podem seguir em paralelo depois, coordenando contratos dos repositórios. Integrar 05–11 antes de habilitar login na UI.
- Provedor: 13 e 14 independem entre si após 12; dividir arquivos por método e integrar o adaptador compartilhado uma vez. 15–16 consolidam sessão com o grafo real.
- UX e ciclo de vida: 18, 19, 21 e 23 têm trilhas independentes após seus pré-requisitos. Reservar HomeScreen, AppNavigation e tela Conta a um integrador e expor callbacks para telas filhas. Coordenar HistoryViewModel com o trabalho da Fase 13 existente. 20 e 22 usam reautenticação compartilhada; integrar contrato antes dos consumidores.
- Liberação: 24 e 25 podem validar a mesma revisão em paralelo, usando contas e instalações de teste separadas. 26 encerra somente após ambas.

## Definition of Done

Cada tarefa tem evidência do teste ou inspeção indicado, código revisado e dependências VERIFIED antes da integração final. Exigir rastreabilidade RFnn → ACnn → TASK → execução identificável; cobrir fluxos alternativos e nenhuma falha de segurança ou integridade em aberto. Conferir preservação de registros e preferências no upgrade, widgets sem vazamento, sessão offline, restauração do mesmo UID, exclusão com confirmação e política pública operacional. Arquivar a verificação no padrão do repositório. A aprovação deste planejamento e a autorização para iniciar a primeira tarefa são portões explícitos.
