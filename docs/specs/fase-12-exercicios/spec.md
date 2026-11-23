# Fase 12 — Exercícios no treino em andamento

| Identificação | Valor |
|---|---|
| ID | `fase-12-exercicios` |
| Status | `DRAFT` |
| Data | 21/11/2026 |
| Aprovação | Decisões de produto registradas na entrevista. Aprovação formal do documento pendente. |

## 1. Problema e objetivo

Hoje cada exercício guarda uma quantidade de séries, uma carga e um texto de repetições. O usuário precisa registrar o que fez **em cada série**, inclusive quando muda a carga ou faz menos repetições que o previsto. A tela abaixo é a referência visual. Os nomes e números ilustram uma sessão, não compõem dados iniciais.

![Tela 09 — Treino em andamento](../../../app/images/telas/09-treino-em-andamento.png)

## 2. Escopo e referências

Evoluir a sessão ativa, o início por modelo, a persistência local, o detalhe do histórico e as estatísticas de carga. Reutilizar a entrada Treinos, a navegação e o cronômetro existentes. A fase começa no treino livre ou no modelo já escolhido. Catálogo de exercícios, sincronização remota e reformulação da tela geral de Treinos ficam fora do escopo.

[PRD](../../01-PRD.md) · [Fluxos](../../02-USER-FLOWS.md) · [SDD](../../03-SDD.md) · [Roadmap](../../04-ROADMAP.md) · [Treinos da fase 5](../fase-5-treinos/spec.md) · [Estabilização da fase 10](../fase-10-estabilizacao/spec.md)

## 3. Requisitos funcionais

| ID | Comportamento |
|---|---|
| RF-01 | Abrir ou retomar a única sessão ativa. Exibir estado, nome e tempo decorrido. O menu do tempo mantém pausar, retomar, visão geral e descarte com confirmação. A pausa congela o cronômetro e permite editar e marcar séries. |
| RF-02 | Ao adicionar um exercício, gerar o número informado de séries pendentes. Na aplicação de modelo, copiar nome, ordem, notas, carga e meta para a sessão. Meta fixa positiva preenche as reps da linha. Faixa como 8–12 aparece como sugestão com reps em branco. Aceitar execução fora da faixa. Preservar o modelo quando a sessão for editada. |
| RF-03 | Expandir inicialmente o primeiro exercício. Cada cartão recolhido indica nome e quantidade de séries. No cartão aberto, mostrar Série, Carga, Reps e controle de conclusão. Destacar a primeira pendente em menta. Permitir abrir outro exercício e registrar qualquer linha em qualquer ordem. |
| RF-04 | Registrar reps realizadas como inteiro positivo. Vazio ou zero impede conclusão. Carga é opcional, finita, em kg, maior ou igual a zero e aceita vírgula decimal. Marcar e desmarcar são ações explícitas. Corrigir valores válidos conserva o check. Apagar reps ou zerá-las volta a série para pendente. |
| RF-05 | Acrescentar série ao final copiando carga e reps da última série daquele exercício. A nova linha começa pendente. Permitir remover uma linha e pedir confirmação se estiver concluída. Uma série acrescentada tem o mesmo tratamento das demais, inclusive no histórico. |
| RF-06 | Salvar localmente cada alteração válida. Trocar de aba, girar a tela e reabrir após encerramento do processo recuperam sessão, séries, ordem, valores, checks e estado do cronômetro. Exibir falha de gravação e permitir tentar novamente. |
| RF-07 | Ao finalizar, mostrar quantas séries foram concluídas entre as existentes. Com pelo menos uma concluída, permitir confirmar inclusive em pausa. Com zero, explicar a condição e oferecer continuar ou descartar com confirmação. Cancelar o diálogo permite seguir editando. |
| RF-08 | Histórico lista apenas exercícios com execução e apenas suas séries concluídas, cada uma com reps e carga registrada, quando houver. Incluir séries acrescentadas, sem rótulo de extra. O resumo conta somente exercícios realizados. Para cada exercício e sessão concluída, calcular a maior carga positiva entre as séries concluídas, conforme a regra de evolução já usada. |
| RF-09 | Na atualização do banco de desenvolvimento, descartar sessões antigas de treino de todos os estados e os exercícios dessas sessões. Preservar modelos, seus exercícios e faixas, hábitos, tarefas, registros capilares e os demais dados do banco. |

## 4. Critérios de aceite

| ID | Cenário verificável |
|---|---|
| AC-01 | Em 390 × 844, reproduzir a referência com “Treino A”, supino aberto, remada recolhida, duas linhas 40 kg × 10 marcadas e a terceira 40 kg × 8 pendente. “+ Adicionar exercício” segue os cartões e “Finalizar treino” fica acima da navegação. Em 360 dp com fonte a 130%, teclado e rolagem permitem editar a última linha. TalkBack identifica exercício, número, campo e estado do check. |
| AC-02 | Modelo com metas 10 e 8–12 gera, respectivamente, reps 10 e campo vazio com sugestão. Registrar 14 na segunda é válido. Treino livre também permite inserir exercício com três séries. Reabrir ou repetir a solicitação de início recupera uma sessão íntegra. O modelo original conserva seus valores. |
| AC-03 | Com carga vazia e 12 reps é possível marcar. Com carga 12,5 kg e 8 reps também. Rejeitar reps fracionárias, texto e carga negativa. Desmarcar é reversível. Corrigir 10 para 8 mantém o check. Apagar ou zerar as reps desfaz o check. |
| AC-04 | Marcar a remada antes do supino e editar durante a pausa. O tempo fica parado até retomar. Trocar de aba, girar e matar/reabrir o processo conserva o resultado salvo e a identidade da sessão. Falha de escrita fica visível. |
| AC-05 | Acrescentar uma quarta série após 42,5 kg × 8 cria uma quarta linha pendente com esses valores. Cancelar a remoção de uma série concluída conserva a linha. Confirmar remove somente a escolhida e atualiza a contagem. |
| AC-06 | Com 2/3 concluídas, cancelar a finalização conserva as três linhas. Confirmar encerra uma única vez. Com 0/3 ou 0/0, continuar mantém a sessão e descartar não cria histórico. |
| AC-07 | Concluir uma série original a 40 kg e outra acrescentada a 42,5 kg, deixando uma a 60 kg pendente e remada inteira pendente. O histórico mostra um exercício com as duas execuções, sem indicação de origem. A maior carga é 42,5 kg. O histórico consolidado registra uma sessão. |
| AC-08 | Migrar uma base v8 com sessão ativa, pausada e finalizada em dados de teste, modelos com faixas e registros das outras áreas. Abrir na nova versão, verificar a ausência de sessões antigas e comparar os registros preservados por ID e conteúdo. Um modelo preservado inicia um treino novo. |

## 5. Decisões e verificação

As decisões acima incorporam as três rodadas de produto. A política de descarte aplica-se à migração de desenvolvimento desta fase. A implementação e suas evidências serão acompanhadas pelo [plano](plan.md) e pelas [tarefas](tasks.md).
