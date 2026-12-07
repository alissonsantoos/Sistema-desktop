# 💇‍♀️ Beautiful Studio `v1.0-beta`

![Java](https://shields.io)
![Swing](https://shields.io)
![SQLite](https://shields.io)
![Maven](https://shields.io)
![Status](https://shields.io)

Sistema desktop completo para gestão de salões de beleza, projetado para operar **100% offline** com banco de dados local embarcado.

> 📂 **Armazenamento Local:** Os dados são salvos automaticamente em `%USERPROFILE%\BeautifulStudio\dados\beautiful_studio.db`.

---

## 📑 Índice
- [Compilação e Instalação](#-compilação-e-instalação)
- [Funcionalidades](#-funcionalidades)
- [Perfis de Acesso e Fluxo](#-perfis-de-acesso-e-fluxo)
- [Arquitetura](#-arquitetura)
- [Validação e Escopo](#-validação-e-escopo)

---

## 🛠️ Compilação e Instalação

### Pré-requisitos
* **Java Development Kit (JDK) 21**
* **Apache Maven** (configurado no `PATH` ou instalado em `%USERPROFILE%\Tools\apache-maven-3.9.11`)
* **WiX Toolset 3.x** *(necessário apenas para gerar o executável de instalação)*

### Comandos

| Ação | Comando / Script | Observação |
| :--- | :--- | :--- |
| **Compilar projeto** | `build.bat` | Gera o pacote da aplicação via Maven. |
| **Gerar instalador** | `gerar-instalador.bat` | Empacota a aplicação em um instalador Windows (`.exe`/`.msi`). |

> ⚠️ **Atualização de Versão:** Ao abrir uma nova versão sobre uma instalação existente, o esquema do banco de dados é migrado automaticamente sem perda de dados. Ainda assim, **faça um backup preventivo** antes de atualizar.

---

## ✨ Funcionalidades

### 🧭 Navegação e Produtividade
* **Layout Otimizado:** Remoção da barra superior para maximizar a área de trabalho; o menu lateral centraliza dados do usuário (nome e perfil), alternância de tema e logout.
* **Tela Inicial Inteligente:** Administradores iniciam no **Painel**; demais perfis são direcionados diretamente para a **Agenda**.
* **Atalhos de Teclado:**
  * `Ctrl + 1…9` — Alterna entre os módulos
  * `Ctrl + N` — Cria um novo registro
  * `Ctrl + F` — Foca no campo de busca
  * `Enter` ou `Duplo Clique` — Edita o item selecionado
  * `Delete` — Exclui o item selecionado

### 📊 Painel Gerencial *(Exclusivo para Administradores)*
Substituição de contadores estáticos por indicadores estratégicos de operação e caixa:
* **Indicadores do Dia e Mês:** Atendimentos realizados hoje, faturamento diário, saldo mensal e total de comissões a pagar.
* **Visão Analítica:** Resumo da agenda do dia, histórico de faturamento dos últimos 7 dias e comissões agrupadas por profissional.
* **Relacionamento e Agilidade:** Lista de aniversariantes do mês e botões de atalho para criação rápida.

### 📅 Agenda
* **Multi-procedimentos:** Suporte a múltiplos serviços e profissionais dentro de um mesmo agendamento (executados em sequência ou simultaneamente, com gravação atômica *tudo ou nada*), além da opção de agendamento contínuo para o mesmo cliente.
* **Visualizações e Filtros:** Modos por *Dia, Semana, Mês* ou *Todos*, com filtros por profissional e status, acompanhados de barra de resumo (*total de atendimentos, valor previsto e recebido*).
* **Controle e Validações:** Reagendamento rápido, transição simplificada de status (permitindo finalizar direto a partir de *Agendado* ou *Confirmado*), datas em `DD/MM/AAAA`, horas em `HH:mm`, alertas para horários retroativos e bloqueio inteligente com indicação exata de conflito.

### 💰 Financeiro e Comissões
* **Indicadores Dinâmicos:** Totais recalculados automaticamente conforme o período filtrado.
* **Clareza Visual:** Colunas numéricas com ordenação real e formatação monetária (`R$`), diferenciando entradas (verde) e saídas (vermelho).
* **Liquidação em Lote:** Seleção e pagamento simultâneo de múltiplas comissões.

### 👥 Cadastros
* **Formulários em Duas Colunas:** Validação inline dentro da própria janela.
* **Experiência de Uso:** Busca global em todas as colunas (insensível a acentos), telas de estado vazio orientando o próximo passo e avisos rápidos (*toasts*) no lugar de pop-ups intrusivos.
* **Histórico do Cliente:** Consulta rápida de todos os atendimentos anteriores diretamente no cadastro.

### ⚙️ Configurações e Segurança
* **7 Seções Dedicadas:** Menu interno dividido em *Minha conta, Estabelecimento, Usuários, Aparência, Backup, Lixeira* e *Ajuda e sobre*.
* **Personalização:** Unificação de perfil e senha em *Minha conta* (com nome de exibição) e ajuste de tema (claro/escuro) e tamanho de fonte em *Aparência*.
* **Backup Seguro:** Restauração pela interface com validação de arquivo, backup automático do banco atual antes da substituição e atalho para abrir a pasta de dados.
* **Login:** E-mail memorizado, confirmação de senha no cadastro do primeiro administrador e botão para exibir/ocultar senha.

---

## 🔐 Perfis de Acesso e Fluxo

### Perfis de Usuário

| Perfil | Permissões |
| :--- | :--- |
| **Administrador** | Acesso total a todos os módulos, incluindo *Painel* e *Configurações*. |
| **Recepção** | Gestão de clientes, agenda e consulta ao catálogo de serviços. |
| **Financeiro** | Controle de fluxo de caixa (entradas/saídas) e pagamento de comissões. |

### Fluxo Operacional Padrão
```text
1. Cadastros (Profissionais + Serviços + Clientes)
       │
       ▼
2. Agendamento na Agenda
       │
       ▼
3. Finalização do Atendimento (Escolhe forma de pagamento ──► Gera Entrada + Comissão)
       │
       ▼
4. Acerto em Comissões (Baixa o pagamento ──► Gera Saída no caixa)
```

---

## 🏗️ Arquitetura

O projeto segue uma arquitetura em camadas para separação de responsabilidades:

```text
view (Swing / FlatLaf) ──► controller ──► service (Regras & Autorização) ──► dao ──► SQLite
```

* **Padronização de Tabelas:** As telas de listagem herdam de `PainelTabela` e utilizam tipos estruturados da classe `Formatos` para garantir ordenação numérica/cronológica correta sem perder a formatação visual.
* **Banco de Dados:** O schema base reside em `src/main/resources/database/schema.sql`, enquanto as atualizações estruturais são aplicadas via migrações aditivas em `Database.init()`.

---

## 🧪 Validação e Escopo

### Status de Testes
* **✅ Homologado (Linux / Xvfb com Java 21):** Compilação, regras de negócio (conflito de horário, reagendamento, finalização, prevenção de pagamento duplicado, backup/restauração e validação de arquivo inválido) e captura visual de todas as telas nos temas claro e escuro.
* **⏳ Pendente de Homologação:** Execução nativa em ambiente Windows, empacotamento via Maven Shade e teste do instalador gerado pelo WiX. *(Siga o roteiro completo em `docs/USABILIDADE.md`)*.

### Limitações Conhecidas (`v1.0`)
* Não possui logs de auditoria, estornos, aplicação de descontos, pagamentos parciais, folha de pagamento, exportação nativa (`PDF`/`XLSX`) ou suporte a múltiplas unidades.
* A restauração de backup deve ser realizada com **apenas uma instância** do sistema aberta.
