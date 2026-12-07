# Beautiful Studio 1.0 (Versão teste)

Gestão para salão de beleza. Java 21 · Swing + FlatLaf · SQLite · Maven. Funciona offline; os dados ficam em `%USERPROFILE%\BeautifulStudio\dados\beautiful_studio.db`.

**Build:** `build.bat` (Maven no PATH ou em `%USERPROFILE%\Tools\apache-maven-3.9.11`). **Instalador:** `gerar-instalador.bat` (requer WiX 3.x).
Atualizando de uma versão anterior? Basta abrir: o banco é migrado sem perder dados. Faça um backup antes por precaução.


**Navegação**
- Sem barra superior: o menu lateral agora mostra o usuário (nome, perfil), alternância de tema e Sair. Mais área útil para o conteúdo.
- Atalhos `Ctrl+1…9` trocam de módulo; `Ctrl+N` novo; `Ctrl+F` busca; `Enter`/duplo clique edita; `Delete` exclui.
- Administrador abre no **Painel**; demais perfis abrem na **Agenda**.

**Painel (admin)** — troca contadores de cadastros (pouco úteis) por: atendimentos de hoje, faturamento do dia, saldo do mês, comissões a pagar, agenda de hoje, faturamento dos 7 dias, comissões por profissional, aniversariantes do mês e atalhos de criação.

**Agenda** — **vários procedimentos por agendamento** (cada um com seu serviço e profissional; em sequência ou ao mesmo tempo; tudo ou nada) e opção de continuar agendando para o mesmo cliente; visão por dia/semana/mês/todos com navegação, filtros por profissional e status, resumo (atendimentos, previsto, recebido), **reagendamento**, atualização de status mostrando só as opções válidas (agora é possível finalizar direto de Agendado/Confirmado), datas em DD/MM/AAAA e hora HH:mm, serviço com preço e duração, aviso de horário no passado e mensagem de conflito indicando o horário ocupado.

**Financeiro / Comissões** — indicadores do período filtrado, valores numéricos ordenáveis e formatados (R$), entradas em verde e saídas em vermelho, **pagamento de várias comissões de uma vez**.

**Cadastros** — formulários em duas colunas com validação dentro da janela, busca em todas as colunas e sem acento, estado vazio orientando o próximo passo, aviso rápido no lugar de janelas "salvo com sucesso", **histórico de atendimentos do cliente**.

**Configurações** — 7 seções com menu interno (Minha conta · Estabelecimento · Usuários · Aparência · Backup · Lixeira · Ajuda e sobre). Perfil e senha foram unidos em *Minha conta* (agora com nome de exibição); tema e tamanho de texto em *Aparência*; **restauração de backup pela interface** (valida o arquivo e guarda uma cópia do banco atual antes de substituir); abrir pasta dos dados.

**Login** — e-mail lembrado, confirmação de senha ao criar o primeiro administrador, botão de revelar senha.

## Perfis
Administrador: tudo. Recepção: clientes, agenda e consulta de serviços. Financeiro: financeiro e comissões. Painel e Configurações são exclusivos do administrador.

## Fluxo
Cadastre profissionais (comissão), serviços (preço/duração) e clientes → agende → atualize o status até **Finalizar** escolhendo a forma de pagamento (gera entrada e comissão na mesma transação) → pague comissões em *Comissões* (gera saída).

## Arquitetura
`view` (Swing) → `controller` → `service` (regras e autorização) → `dao` → SQLite. Telas de lista herdam de `PainelTabela`; valores de tabela usam tipos em `Formatos` (ordenam certo e exibem formatados). Schema em `src/main/resources/database/schema.sql`; migrações aditivas em `Database.init()`.

## Validação desta entrega
Testado com Java 21 em ambiente Linux (Xvfb): compilação, regras de negócio (conflito de horário, reagendamento, finalização, pagamento duplicado, backup e restauração, arquivo inválido) e captura de todas as telas nos temas claro e escuro. **Não testado:** Windows, Maven/shade e instalador. Faça uma rodada de homologação em `docs/USABILIDADE.md`.

## Limites conhecidos
Sem auditoria, estornos, descontos, pagamentos parciais, folha de pagamento, exportação PDF/XLSX nativa e múltiplas unidades. Restaure backups com uma única instância aberta.
