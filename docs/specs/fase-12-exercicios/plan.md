# Plano técnico — Fase 12: Exercícios

**Feature ID** `fase-12-exercicios` · **Data** 21/11/2026 · **Estado** Planejamento para revisão.

## 1. Ponto de partida

A [spec](spec.md) estende o fluxo de treinos existente. `ActiveWorkoutView` já possui cronômetro com menu, cartões e botão fixo. Hoje ela desenha uma linha de resumo por exercício. `WorkoutExercise` e seu mapper transportam carga e reps agregadas. `WorkoutTemplateRepositoryImpl.applyTemplate` cria a sessão e depois insere os exercícios em um laço. `WorkoutDao` fornece a sessão observável e a lista de concluídas. `GetWorkoutStatisticsUseCase` lê a carga do exercício. Esses são os pontos de integração.

## 2. Arquitetura proposta

1. **Representação.** Usar uma linha de execução por série com ID estável, FK do exercício com exclusão em cascata, posição única dentro do exercício, carga opcional, reps inteiras opcionais e check. Guardar a prescrição de reps do exercício separada das reps realizadas. A prescrição acompanha a sessão mesmo se o modelo for alterado. Interpretar uma meta fixa positiva como valor inicial e qualquer faixa como dica. Conservar texto legado do modelo.
2. **Room.** Partir do schema 8. Registrar a migração 8→9 no provider e exportar o schema. Limpar apenas exercícios de sessão e sessões durante essa migração. Usar as linhas de série como fonte do total, da carga e das reps na sessão nova. Se colunas agregadas precisarem permanecer por compatibilidade estrutural, restringi-las à prescrição/inicialização. Derivar a execução sempre das linhas. Carregar sessão → exercícios → séries em leitura transacional e ordenar explicitamente por posição.
3. **Comandos de escrita.** Criar o exercício e suas linhas em uma transação. Aplicar um modelo inteiro em uma transação que também verifica a existência de sessão ativa. Uma sessão já existente, inclusive livre e vazia, deve ser retomada. Para edição, atuar pelo ID da série e conferir o estado da sessão dentro da transação. Escrever o estado desejado do check. Remoção de linha mantém IDs e ordem relativa das restantes. Adição usa posição livre ao final. Com zero linhas, usar defaults do exercício, e a primeira linha recebe número 1.
4. **Estado de tela.** Reutilizar o fluxo Room → repositório → WorkoutViewModel → Compose. Manter somente foco, expansão e texto intermediário de digitação na UI. Preservar “12,” enquanto a pessoa digita. Serializar escritas da mesma linha e confirmar a edição atual antes de marcar ou finalizar. Reutilizar a apresentação de erros do módulo. O relógio atualiza tempo decorrido independentemente da gravação.
5. **Fechamento.** A confirmação usa contagens atuais. Revalidar a sessão e a existência de pelo menos um check em transação. Para uma sessão concluída, disponibilizar nos leitores somente séries realizadas e exercícios com alguma execução. Centralizar essa projeção no caminho de leitura das sessões concluídas para atender histórico do treino, histórico consolidado e estatísticas. Preservar duração, título, data e identidade.
6. **Interface.** Evoluir os componentes existentes com tokens do tema local. A referência usa Inter, fundo escuro e menta. Usar chaves de linha estáveis, descrição acessível para o controle de conclusão e foco que permita completar a edição com o teclado aberto. Preservar edição de nome/notas e remoção de exercício. Encaminhar a alteração de quantidade às ações por série para proteger os registros individuais.

## 3. Ordem e cobertura

| Etapa | Tarefas | Aceite |
|---|---|---|
| Domínio, prescrição, schema e leitura | 01–05 | AC-02, AC-03, AC-04, AC-08 |
| Escrita da sessão e das séries | 06–12 | AC-02 a AC-06 |
| Leitura histórica e estatística | 13–14 | AC-07 |
| Estado de tela e interação | 15–20 | AC-01 a AC-07 |
| Verificação integrada | 21–22 | AC-01 a AC-08 |

As dependências individuais estão no [tasks.md](tasks.md). As alterações devem compilar em cada etapa. Introduzir assinaturas aditivas e adaptar implementações falsas usadas pelos testes quando o contrato ganhar métodos. Retirar leitores agregados de execução ao conectar seus substitutos.

## 4. Riscos e validação

| Risco | Como verificar |
|---|---|
| Perda acidental de outras áreas na migração | Executar migração real sobre schema 8 com sentinelas em todas as áreas e comparar o conteúdo preservado. Conferir também instalação limpa. |
| Template parcialmente aplicado, check duplicado ou escrita após finalizar | Testar rollback, chamadas concorrentes, comando repetido e rejeição de mutação tardia usando Room. |
| Número digitado substituído a cada tick | Testar carga decimal, troca de foco e toque imediato em concluir. Injetar falha de escrita e repetir a ação. |
| Históricos e estatísticas divergentes | Usar o mesmo conjunto de dados de AC-07 em todos os leitores. Atualizar fixtures anteriores que finalizavam treinos sem execução. |
| Layout e restauração | Comparar captura a 390 × 844 com a referência e validar largura 360 dp, fonte 130%, TalkBack e processo recriado. |

## 5. Revisão e evidências

Executar na implementação `.\gradlew.bat :app:testDebugUnitTest`, `.\gradlew.bat :app:connectedDebugAndroidTest` com dispositivo e `.\gradlew.bat :app:lintDebug :app:assembleDebug`. Registrar resultados por tarefa conforme o [processo da pasta de specs](../README.md). **Decisão técnica pendente de revisão.** Os cenários deste plano são validações previstas.
