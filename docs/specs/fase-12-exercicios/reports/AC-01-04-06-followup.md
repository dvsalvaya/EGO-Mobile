# Tentativa complementar — AC-01, AC-04 e AC-06

**Data:** 23/11/2026  
**Base:** `865adf0` (`feat(workouts): implement per-set exercise tracking`)  
**Ambiente:** Windows; AVD `Medium_Phone_API_37.0` (Android 17 / API 37).

## Resultado desta execução

O AVD foi iniciado por `orca emulator attach Medium_Phone_API_37.0 --json` e aparece no ADB como `emulator-5554 device`. No entanto, as chamadas `adb -s emulator-5554 shell wm size`, `wm density`, `settings get system font_scale`, `settings get system accelerometer_rotation`, `settings get system user_rotation`, `getprop sys.boot_completed` e `shell echo READY` não retornaram dentro de 30 segundos. O attach do Orca também permaneceu sem resposta. Não alterei configuração do dispositivo; portanto, não houve configuração a restaurar. Não foi possível instalar/abrir a aplicação nem observar UI nesta tentativa.

A captura preexistente `AC-01-360dp-130-keyboard.png` foi inspecionada: documenta o teclado aberto e os campos, mas o enquadramento visível contém apenas duas linhas e não demonstra edição da última linha, scroll até ela, TalkBack ou árvore de acessibilidade. Não a considero evidência suficiente para AC-01 completo.

## Critérios e tarefas

| Critério | Resultado | Status da tarefa |
|---|---|---|
| AC-01 / TASK-21 | Captura parcial existente; falta verificar última linha com scroll, estado/campos/ação via TalkBack ou árvore observável. | `PENDING` |
| AC-04 / TASK-20 | Evidência instrumentada anterior cobre pausa e duração congelada; rotação e morte/reabertura real com sessão ativa continuam sem validação nesta execução. | `PENDING` |
| AC-06 / TASK-19 | O diff inclui cenários de continuar e descartar em 0/0 e 0/3, além do teste de transação/rollback de inserção das séries. Não foi possível executá-los no emulador nesta tentativa; 2/3 cancelar/confirmar e rollback precisam permanecer sem status VERIFIED até execução. | `PENDING` |

O estado `DRAFT` da spec é administrativo e não impediu esta tentativa. As tarefas ficam `PENDING` porque os critérios manuais e os testes alterados ainda não foram observados/executados com sucesso nesta execução; não há alegação de aprovação da fase.

## Bloqueio técnico

O próximo passo é recuperar o AVD/ADB shell ou usar outro emulador Android disponível, ler e guardar as configurações originais, executar os cenários de UI e processo, restaurar rotação/fonte/tamanho e então atualizar os estados/evidências. O bloqueio é exclusivamente o AVD/ADB sem resposta ao shell, não o status documental `DRAFT`.
