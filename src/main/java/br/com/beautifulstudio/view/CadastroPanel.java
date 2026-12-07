package br.com.beautifulstudio.view;

import br.com.beautifulstudio.controller.CadastroController;
import br.com.beautifulstudio.model.Cadastro;
import br.com.beautifulstudio.service.OperacaoService;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Clientes, profissionais e serviços (e suas lixeiras). */
public class CadastroPanel extends PainelTabela implements Criavel {

    private final CadastroController c;
    private final OperacaoService op;
    private final Cadastro.Tipo t;
    private final boolean lixo;
    private List<Cadastro> dados = List.of();
    private final JButton novo = Ui.primario("Novo", "mais");
    private final JButton editar = Ui.botao("Editar", "editar");
    private final JButton historico = Ui.botao("Histórico", "historico");
    private final JButton excluir;

    public CadastroPanel(CadastroController c, OperacaoService op, Cadastro.Tipo t) { this(c, op, t, false); }

    public CadastroPanel(CadastroController c, OperacaoService op, Cadastro.Tipo t, boolean lixo) {
        super(lixo ? t.titulo : t.titulo, icone(t), colunas(t), "Buscar em " + t.titulo.toLowerCase());
        setName(t.titulo.toLowerCase());
        this.c = c;
        this.op = op;
        this.t = t;
        this.lixo = lixo;
        if (lixo) { setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0)); semTitulo(); }
        excluir = lixo ? Ui.botao("Restaurar", "restaurar") : Ui.botao("Excluir", "lixeira");
        if (!lixo) {
            acoes.add(novo);
            acoes.add(editar);
            if (t == Cadastro.Tipo.CLIENTES && op.podeEscrever("Agenda")) acoes.add(historico);
        }
        acoes.add(excluir);
        novo.addActionListener(e -> novo());
        editar.addActionListener(e -> editarSelecionado());
        historico.addActionListener(e -> historico());
        excluir.addActionListener(e -> excluirSelecionado());
        acaoPadrao(lixo ? this::excluirSelecionado : this::editarSelecionado);
        acaoTecla("DELETE", this::excluirSelecionado);
        Tema.atalho(this, "ctrl N", () -> { if (novo.isEnabled() && !lixo) novo(); });
        switch (t) {
            case CLIENTES -> larguras(220, 130, 200, 60, 130);
            case PROFISSIONAIS -> larguras(220, 100, 160, 140);
            case SERVICOS -> larguras(260, 120, 100);
        }
        recarregar();
    }

    private static String icone(Cadastro.Tipo t) {
        return switch (t) { case CLIENTES -> "pessoas"; case PROFISSIONAIS -> "pessoa"; case SERVICOS -> "tesoura"; };
    }

    private static String[] colunas(Cadastro.Tipo t) {
        return switch (t) {
            case CLIENTES -> new String[]{"ID", "Nome", "Telefone", "E-mail", "Idade", "CPF"};
            case PROFISSIONAIS -> new String[]{"ID", "Nome", "Comissão", "Cargo", "Salário mensal"};
            case SERVICOS -> new String[]{"ID", "Serviço", "Preço", "Duração"};
        };
    }

    @Override protected String vazioTitulo() {
        if (lixo) return "A lixeira está vazia";
        return switch (t) { case CLIENTES -> "Nenhum cliente cadastrado"; case PROFISSIONAIS -> "Nenhum profissional cadastrado"; case SERVICOS -> "Nenhum serviço cadastrado"; };
    }
    @Override protected String vazioSub() { return lixo ? "Registros excluídos ficam aqui por 7 dias." : "Cadastre o primeiro para começar a agendar atendimentos."; }
    @Override protected String vazioAcao() { return !lixo && novo.isEnabled() ? "Novo cadastro" : null; }
    @Override protected void aoClicarVazio() { novo(); }

    private void recarregar() {
        try {
            dados = c.listar(t, "", lixo);
            var rows = new java.util.ArrayList<Object[]>();
            for (var r : dados) rows.add(linha(r));
            linhas(rows);
            novo.setEnabled(c.service().podeEditar(t));
        } catch (Exception e) {
            Dialogos.erro(this, e);
        }
    }

    private Object[] linha(Cadastro r) {
        return switch (t) {
            case CLIENTES -> new Object[]{r.id(), r.nome(), Campos.formatar(r.detalhe(), "telefone"), r.email().isBlank() ? "—" : r.email(), r.idade(), r.cpf().isBlank() ? "—" : Campos.formatar(r.cpf(), "cpf")};
            case PROFISSIONAIS -> new Object[]{r.id(), r.nome(), new Formatos.Percentual(Long.parseLong(r.detalhe())), r.cargo().isBlank() ? "—" : r.cargo(), new Formatos.Moeda(r.salario())};
            case SERVICOS -> new Object[]{r.id(), r.nome(), new Formatos.Moeda(Long.parseLong(r.detalhe())), new Formatos.Minutos(r.numero())};
        };
    }

    @Override protected void selecaoMudou() {
        if (excluir == null) return;
        boolean sel = tabela.getSelectedRow() >= 0, pode = c.service().podeEditar(t);
        editar.setEnabled(sel && pode);
        historico.setEnabled(sel);
        excluir.setEnabled(sel && pode);
    }

    private Cadastro selecionado() {
        int m = linhaModelo();
        return m < 0 ? null : dados.stream().filter(r -> r.id() == ((Number) model.getValueAt(m, 0)).longValue()).findFirst().orElse(null);
    }

    private void editarSelecionado() {
        var r = selecionado();
        if (r != null && !lixo && c.service().podeEditar(t)) form(r);
    }

    @Override public void novo() { if (!lixo && c.service().podeEditar(t)) form(null); }

    private void excluirSelecionado() {
        var r = selecionado();
        if (r == null || !c.service().podeEditar(t)) return;
        String msg = lixo ? "Restaurar \"" + r.nome() + "\"?" : "Mover \"" + r.nome() + "\" para a lixeira? Você poderá restaurar por até 7 dias.";
        if (!Tema.confirmar(this, msg, lixo ? "Restaurar" : "Mover para lixeira")) return;
        try {
            c.excluir(t, r.id(), lixo);
            recarregar();
            Dialogos.aviso(this, lixo ? "Registro restaurado." : "Movido para a lixeira.");
        } catch (Exception x) {
            Dialogos.erro(this, x);
        }
    }

    private void historico() {
        var r = selecionado();
        if (r == null) return;
        try {
            var rows = op.historicoCliente(r.id());
            var m = new javax.swing.table.DefaultTableModel(new String[]{"Data", "Serviço", "Profissional", "Valor", "Status"}, 0) {
                @Override public boolean isCellEditable(int a, int b) { return false; }
            };
            long total = 0;
            int feitos = 0;
            LocalDateTime ultima = null;
            for (var x : rows) {
                var ini = LocalDateTime.parse(x[0].toString());
                m.addRow(new Object[]{new Formatos.DataHora(ini), x[1], x[2], new Formatos.Moeda(((Number) x[3]).longValue()), Formatos.Rotulo.de(x[4].toString())});
                if (x[4].equals("FINALIZADO")) {
                    feitos++;
                    total += ((Number) x[3]).longValue();
                    if (ultima == null || ini.isAfter(ultima)) ultima = ini;
                }
            }
            var tb = new JTable(m);
            Tema.tabela(tb);
            tb.setAutoCreateRowSorter(true);
            var sp = new JScrollPane(tb);
            sp.setPreferredSize(new Dimension(640, 280));
            sp.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
            var corpo = new JPanel(new BorderLayout(0, 12));
            corpo.setOpaque(false);
            corpo.add(Ui.suave(rows.isEmpty() ? "Este cliente ainda não tem atendimentos."
                : feitos + " atendimento(s) finalizado(s) · " + Formatos.moeda(total) + " gastos · última visita em " + (ultima == null ? "—" : ultima.format(Formatos.DATA))), BorderLayout.NORTH);
            corpo.add(sp);
            Dialogos.informacao(this, "Histórico — " + r.nome(), corpo);
        } catch (Exception e) {
            Dialogos.erro(this, e);
        }
    }

    private void form(Cadastro r) {
        boolean novoReg = r == null;
        var nome = new JTextField(novoReg ? "" : r.nome());
        var d = new JTextField(novoReg ? "" : (t == Cadastro.Tipo.CLIENTES ? Campos.formatar(r.detalhe(), "telefone") : BigDecimal.valueOf(Long.parseLong(r.detalhe()), 2).toPlainString().replace('.', ',')));
        var n = new JTextField(novoReg ? "" : Integer.toString(r.numero()));
        var email = new JTextField(novoReg ? "" : r.email());
        var nasc = new JTextField(novoReg || r.nascimento().isBlank() ? "" : LocalDate.parse(r.nascimento()).format(Formatos.DATA));
        var cpf = new JTextField(novoReg ? "" : Campos.formatar(r.cpf(), "cpf"));
        var cargo = new JTextField(novoReg ? "" : r.cargo());
        var salario = new JTextField(novoReg ? "" : BigDecimal.valueOf(r.salario(), 2).toPlainString().replace('.', ','));
        Campos.limite(nome, t == Cadastro.Tipo.SERVICOS ? 60 : 80);
        Campos.limite(email, 100);
        Campos.limite(cargo, 40);
        Campos.mascara(n, "inteiro");
        Campos.mascara(salario, "moeda");
        Campos.mascara(cpf, "cpf");
        Campos.mascara(nasc, "data");
        Campos.mascara(d, switch (t) { case CLIENTES -> "telefone"; case PROFISSIONAIS -> "percentual"; case SERVICOS -> "moeda"; });
        nome.putClientProperty("JTextField.placeholderText", t == Cadastro.Tipo.SERVICOS ? "Ex.: Corte feminino" : "Nome completo");
        d.putClientProperty("JTextField.placeholderText", switch (t) { case CLIENTES -> "(00) 00000-0000"; case PROFISSIONAIS -> "Ex.: 40"; case SERVICOS -> "Ex.: 80,00"; });
        n.putClientProperty("JTextField.placeholderText", "Ex.: 45");
        cpf.putClientProperty("JTextField.placeholderText", "000.000.000-00");
        nasc.putClientProperty("JTextField.placeholderText", "DD/MM/AAAA");
        email.putClientProperty("JTextField.placeholderText", "nome@email.com");
        cargo.putClientProperty("JTextField.placeholderText", "Ex.: Cabeleireira, Manicure");
        salario.putClientProperty("JTextField.placeholderText", "0,00");

        var f = new Ui.Form().campo("Nome *", nome);
        switch (t) {
            case CLIENTES -> f.campos("Telefone com DDD *", d, "CPF (opcional)", cpf).campos("E-mail (opcional)", email, "Nascimento (opcional)", nasc);
            case PROFISSIONAIS -> f.campos("Comissão (%) *", d, "Salário mensal (R$)", salario).campo("Cargo / função", cargo);
            case SERVICOS -> f.campos("Preço (R$) *", d, "Duração (minutos) *", n);
        }
        String titulo = (novoReg ? "Novo " : "Editar ") + switch (t) { case CLIENTES -> "cliente"; case PROFISSIONAIS -> "profissional"; case SERVICOS -> "serviço"; };
        boolean ok = Dialogos.formulario(this, titulo, null, f.pronto(460), "Salvar", () ->
            c.salvar(t, novoReg ? 0 : r.id(), nome.getText(), d.getText(), n.getText(), email.getText(), nasc.getText(), cargo.getText(), salario.getText(), cpf.getText()));
        if (ok) {
            recarregar();
            Dialogos.aviso(this, novoReg ? "Cadastro criado." : "Alterações salvas.");
        }
    }
}
