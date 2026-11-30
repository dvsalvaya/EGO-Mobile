# Fase 14 — Authentication & Account Management

| Identificação | Valor |
|---|---|
| ID | `fase-14-autenticacao-e-gestao-de-conta` |
| Status | DRAFT |
| Data | 30/11/2026 |
| Aprovação | Decisões de escopo fornecidas pelo proprietário. Aprovação formal da Spec e do plano pendente. Registrar data e aprovador antes da execução. |

## 1. Problema e objetivo

Hoje, quem usa a instalação compartilha o mesmo conjunto de registros. A atualização deve preservar o uso integral como convidado e permitir que a pessoa escolha uma conta, separe seus registros no aparelho e volte a eles após sair. Autenticação é remota. O conteúdo de organização pessoal continua local. Entrar no mesmo UID em outro aparelho abre um perfil sem os registros do primeiro.

## 2. Escopo e histórias

- Como convidado, quero abrir a Home até sem rede, registrar minha rotina, consultar o histórico e usar os widgets sem criar conta.
- Como usuário que decide entrar, quero conferir qual conta receberá meus registros e poder recusar a transferência.
- Como pessoa que compartilha o aparelho, quero sair e recuperar meus registros apenas quando entrar novamente na mesma conta.
- Como titular, quero entender o tratamento dos dados, corrigir meu perfil, exportar meus registros e solicitar sua exclusão dentro ou fora do app.

O provedor aprovado é Firebase Authentication no Spark. Cadastro por senha ou Google é opcional. Coletar apenas e-mail e nome opcional como atributos de perfil. UID e provedores são metadados técnicos. Fora do escopo ficam Firestore, nuvem para registros, sincronização, backup remoto, backend próprio, biometria, PIN, bloqueio automático, MFA remoto, telefone, assinaturas, pagamentos, Analytics, rastreamento, fotos e refatoração de módulos sem relação com identidade.

## 3. Requisitos, alternativas e critérios de aceite

P0 protege acesso, integridade ou controle da conta. P1 completa a experiência. Ambos são obrigatórios para liberar a Spec. Cada AC abaixo é um cenário de teste de caixa-preta.

| RF / prioridade | Regra e fluxo principal | Alternativa e aceite verificável |
|---|---|---|
| RF01 P0 · Convidado | Primeira abertura cria identidade estritamente local e abre Home. | AC01 Instalar em modo avião, criar dados nos quatro módulos, consultar histórico e widgets, reiniciar e reencontrá-los sem diálogo de login. |
| RF02 P1 · Cadastro | Configurações → Conta → Criar conta. Validar e-mail, senha e nome opcional, criar identidade online e oferecer verificação. | AC02 Senha fora da política recebe orientação. Com dados válidos nasce um UID. Se falhar apenas o envio, permitir reenvio sem recriar conta. Erro de cadastro não transfere registros. |
| RF03 P0 · Verificação | Exibir pendência e permitir reenvio com intervalo. Ao voltar do link, recarregar usuário e confirmar o estado do provedor. | AC03 Link expirado, offline ou cota mantêm pendência. Após link válido, o mesmo UID aparece verificado. Proposta de proteção: só oferecer transferência para conta com endereço verificado. |
| RF04 P0 · Senha | Entrar online, resolver UID e abrir seus dados locais. | AC04 Conta inexistente e senha incorreta recebem o mesmo erro público. Falha ou cancelamento mantém o perfil de origem. UID diferente com e-mail reutilizado não abre dados antigos. |
| RF05 P1 · Google | Ação explícita abre Credential Manager, autentica a credencial Google no Firebase e resolve o UID. | AC05 Cobrir conta já autorizada, primeira autorização, seletor cancelado, ausência de credencial e falha do Play Services. Cancelar conserva origem. Sucesso retorna ao mesmo perfil nas entradas seguintes. |
| RF06 P1 · Recuperação | Solicitar envio de link por e-mail, com resposta neutra para endereço conhecido ou desconhecido. | AC06 Link válido permite entrar com nova senha. Reuso/expiração exige novo pedido. Sem rede ou sob limitação, indicar indisponibilidade sem revelar cadastro. |
| RF07 P0 · Sessão | Inicializar em estado neutro até conciliar SDK, vínculo persistido e intenção durável de saída/exclusão. | AC07 Após morte do processo, restaurar apenas o perfil correspondente. Marcador local sozinho nunca abre conta. Revogação constatada online bloqueia acesso e exige login. |
| RF08 P0 · Migração | Mostrar destino, tipos, contagens, preferências e conflitos antes de mover dados do convidado deste aparelho. | AC08 Aceitar move exatamente o lote mostrado uma vez, com seus filhos. Recusar mantém tudo no convidado, abre a conta e permite reconsiderar. Alteração do lote exige nova confirmação. |
| RF09 P0 · Isolamento | Toda leitura, escrita, seleção, operação pendente e projeção pertence à identidade ativa. | AC09 Com dados distinguíveis em convidado/A/B, testar consultas por ID alheio, totais, edição, histórico, volta, rotação, widgets e callback atrasado. Nenhum lê nem altera dado alheio. |
| RF10 P0 · Logout | Sair funciona offline, encerra sessão e limpa seleção de credencial e estado visual. | AC10 Convidado volta com seus registros. Reinício e clique em widget antigo não restauram A. Novo login no UID A recupera o mesmo inventário. |
| RF11 P0 · Exclusão definitiva | Informar alcance, oferecer exportação, confirmar e reautenticar online antes de excluir o UID e os dados associados controlados nesta instalação. Disponibilizar pedido externo. | AC11 Cancelar conserva tudo. Simular queda antes/depois de cada confirmação remota/local. Mostrar pendência até concluir, preservar B e convidado. Página externa funciona sem instalar o app. |
| RF12 P0 · Offline | Perfil autenticado e restaurável continua operacional com dados locais ao perder rede ou cota. | AC12 Reiniciar offline, editar, consultar e exportar no perfil anterior. Primeiro login, troca remota e operações de segurança aguardam rede. Revogação remota fica indetectável offline até validação online. |
| RF13 P1 · Senha | Conta com provedor senha comprova identidade recente e muda senha segundo política do projeto. | AC13 Nova senha autentica, antiga falha. Falha de rede não anuncia mudança. Conta somente Google recebe opção de vincular método. |
| RF14 P1 · Perfil | Editar/remover nome opcional. Para e-mail do método senha, reautenticar e verificar novo endereço antes de efetivar. Mostrar endereço gerenciado pelo Google quando aplicável. | AC14 Reload confirma o novo e-mail sem mudar UID ou registros. Cancelamento, colisão ou link vencido mantêm endereço confirmado. Nome vazio volta ao tratamento padrão. |
| RF15 P0 · Vínculo | Comprovar sessão atual e controle do segundo método. Vincular explicitamente ao UID ativo. | AC15 Entrar pelos dois métodos abre o mesmo UID. Credencial em outro UID, endereço sem prova ou callback para sessão anterior interrompe vínculo sem fusão ou transferência. |
| RF16 P1 · Privacidade | Configurações oferece política legível offline, versão pública HTTPS, contato e caminho externo de exclusão. | AC16 Convidado e conta acessam finalidade, retenção, direitos, alcance local e contato. Testar URL pública sem login para ler instruções. |
| RF17 P1 · Exportação | Ação explícita no perfil ativo gera JSON UTF-8 versionado contendo dados de perfil, preferências e todos os registros e relações, inclusive histórico e séries. Escolher destino no seletor Android. | AC17 Exportar offline em A e convidado, conferir contagens, campos e relações. Zero dados de B, segredos ou metadados internos de sessão. Cancelar ou falhar na gravação não anuncia conclusão. |

## 4. Regras transversais e experiência

Entrada secundária em Configurações pela Home. Usar tema escuro e componentes Compose do EGO. A tela Conta distingue “Convidado neste aparelho”, “E-mail pendente” e “Conectado” com texto. Formulários mostram rótulos persistentes, ação principal, erro no campo e progresso que impede envio duplo. Em migração e exclusão, identificar origem, destino e consequência, com saída por Cancelar. Validar foco, TalkBack, escala de fonte e alvos de toque de 48 dp. Voltar fecha primeiro o fluxo secundário. Nunca sugerir que o histórico foi enviado à nuvem.

- **Segurança.** Senhas apenas em memória efêmera durante entrada. SDK oficial administra tokens. HTTPS em produção, reautenticação para senha, e-mail, vínculo e exclusão. Sanitizar logs e relatórios. Nenhum segredo administrativo no cliente. Aplicar política de senha e proteção contra enumeração no provedor, além de limitação de reenvio e tratamento antiabuso no cliente.
- **Privacidade.** Sair conserva registros inacessíveis aos demais perfis. Apagar dados locais remove a cópia no aparelho e não encerra a conta remota. Exclusão definitiva encerra o UID e apaga o conteúdo sob alcance do fluxo. Explicar limites para dispositivos desconectados e arquivos exportados pelo titular. Limpar armazenamento pelo Android afeta todos os perfis do aparelho.
- **Integridade.** Nenhuma migração destrutiva. Operações repetidas, interrupção por falta de espaço, concorrência e mudança de identidade devem preservar conteúdo, chaves e relações. Acesso offline pressupõe aparelho desbloqueado com sessão existente. Uma pessoa com acesso à mesma sessão pode usá-la.
- **Custo.** Somente Spark sem faturamento. Hospedagem estática gratuita em subdomínio fornecido. Nenhum serviço comercial obrigatório, servidor, VPS, domínio próprio ou dependência de recursos pagos. A taxa única da Play é a única despesa planejada. Ao atingir cota, adiar a operação online e manter as funções locais.
- **Conflito de vigência (decisão do proprietário).** Quando os dois perfis têm treino em andamento/pausado ou rotina capilar vigente, escolher qual continua vigente em cada categoria. Preservar as demais como histórico consultável com seus detalhes e sem contabilizar uma conclusão fictícia. Cancelar a escolha cancela a transferência inteira.
- **Portão.** O plano descreve a operação do canal externo. Esta decomposição documenta trabalho futuro. A implementação depende de aprovação explícita.
