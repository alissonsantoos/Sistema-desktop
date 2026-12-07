package br.com.beautifulstudio.view;

import br.com.beautifulstudio.service.DashboardService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/** Painel inicial do administrador: o que importa hoje, em uma tela. */
public class DashboardPanel extends JPanel {

    private final DashboardService ds;
    private final Consumer<String> abrirNovo;

    public DashboardPanel(DashboardService ds, String nome, Consumer<String> abrirNovo) throws Exception {
        super(new BorderLayout());
        this.ds = ds;
        this.abrirNovo = abrirNovo;
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        var resumo = ds.resumo();
        var corpo = new JPanel(new GridBagLayout());
        corpo.setOpaque(false);
        var g = new GridBagConstraints();
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;

        corpo.add(cabecalho(nome), g);
        g.gridy++; g.insets = new Insets(16, 0, 0, 0);
        corpo.add(kpis(resumo), g);

        g.gridy++; g.gridwidth = 1; g.weightx = 0.64; g.weighty = 1; g.fill = GridBagConstraints.BOTH; g.insets = new Insets(16, 0, 0, 8);
        corpo.add(agenda(), g);

        var direita = new JPanel(new GridBagLayout());
        direita.setOpaque(false);
        var r = new GridBagConstraints();
        r.gridx = 0; r.weightx = 1; r.fill = GridBagConstraints.BOTH;
        r.gridy = 0; r.weighty = 0; direita.add(grafico(), r);
        r.gridy = 1; r.insets = new Insets(12, 0, 0, 0); r.weighty = 1; direita.add(comissoes(), r);
        r.gridy = 2; r.weighty = 0; direita.add(aniversariantes(), r);
        g.gridx = 1; g.weightx = 0.36; g.insets = new Insets(16, 8, 0, 0);
        corpo.add(direita, g);

        var scroll = new JScrollPane(corpo);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll);
    }

    private JPanel cabecalho(String nome) {
        var p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        int h = LocalDateTime.now().getHour();
        String saud = h < 12 ? "Bom dia" : h < 18 ? "Boa tarde" : "Boa noite";
        var t = new JPanel(new GridLayout(2, 1, 0, 2));
        t.setOpaque(false);
        var titulo = new JLabel(saud + (nome == null || nome.isBlank() ? "" : ", " + nome.split("[ @]")[0]));
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 26f));
        var d = Ui.suave(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", Formatos.BR)));
        t.add(titulo);
        t.add(d);
        p.add(t, BorderLayout.WEST);
        var a = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        a.setOpaque(false);
        var ag = Ui.primario("Novo agendamento", "calendario");
        var cl = Ui.botao("Novo cliente", "pessoas");
        var lc = Ui.botao("Novo lançamento", "dinheiro");
        ag.addActionListener(e -> abrirNovo.accept("Agenda"));
        cl.addActionListener(e -> abrirNovo.accept("Clientes"));
        lc.addActionListener(e -> abrirNovo.accept("Financeiro"));
        a.add(ag); a.add(cl); a.add(lc);
        p.add(a, BorderLayout.EAST);
        return p;
    }

    private JPanel kpis(DashboardService.Resumo r) {
        var a = new Ui.Kpi("Atendimentos hoje", "calendario", Tema.INFO);
        a.definir(r.finalizadosHoje() + " de " + r.atendimentosHoje(), "finalizados");
        var b = new Ui.Kpi("Faturamento hoje", "dinheiro", Tema.SUCESSO);
        b.definir(Formatos.moeda(r.faturamentoHoje()), "entradas registradas");
        var c = new Ui.Kpi("Saldo do mês", "painel", Tema.ROSA);
        c.definir((r.saldoMes() < 0 ? "− " : "") + Formatos.moeda(Math.abs(r.saldoMes())), "entradas − saídas");
        var d = new Ui.Kpi("Comissões a pagar", "percentual", Tema.ALERTA);
        d.definir(Formatos.moeda(r.comissoesPendentes()), r.comissoesQtd() + " pendente(s)");
        return Ui.linhaKpis(a, b, c, d);
    }

    private JPanel cartao(String titulo, String icone, JComponent conteudo) {
        var c = Tema.cartao(new BorderLayout(0, 10));
        c.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        var t = new JLabel(titulo, Icones.de(icone, 20), SwingConstants.LEFT);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 16f));
        t.setIconTextGap(8);
        c.add(t, BorderLayout.NORTH);
        c.add(conteudo);
        return c;
    }

    private JPanel agenda() throws Exception {
        var m = new DefaultTableModel(new String[]{"Horário", "Cliente", "Serviço", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (var r : ds.agendaHoje()) {
            m.addRow(new Object[]{LocalDateTime.parse(r[1].toString()).toLocalTime().toString(), r[2], r[3] + " · " + r[4].toString().split(" ")[0], Formatos.Rotulo.de(r[5].toString())});
        }
        var cartas = new CardLayout();
        var centro = new JPanel(cartas);
        centro.setOpaque(false);
        var tb = new JTable(m);
        Tema.tabela(tb);
        tb.setRowHeight(38);
        int[] w = {70, 150, 170, 130};
        for (int i = 0; i < w.length; i++) tb.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        tb.getColumnModel().getColumn(0).setMinWidth(80);
        tb.getColumnModel().getColumn(3).setMinWidth(125);
        var sp = new JScrollPane(tb);
        sp.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        centro.add(sp, "t");
        var vazio = new JPanel(new GridBagLayout());
        vazio.setOpaque(false);
        var l = new JPanel(new GridLayout(0, 1, 0, 6));
        l.setOpaque(false);
        var ic = new JLabel(Icones.de("calendario", 40), SwingConstants.CENTER);
        ic.setForeground(Tema.alfa(Tema.SUAVE, 150));
        var txt = new JLabel("Nenhum atendimento para hoje", SwingConstants.CENTER);
        txt.setFont(txt.getFont().deriveFont(Font.BOLD, 15f));
        var bt = Ui.primario("Agendar agora", "mais");
        bt.addActionListener(e -> abrirNovo.accept("Agenda"));
        var bw = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bw.setOpaque(false);
        bw.add(bt);
        l.add(ic); l.add(txt); l.add(bw);
        vazio.add(l);
        centro.add(vazio, "v");
        cartas.show(centro, m.getRowCount() == 0 ? "v" : "t");
        var c = cartao("Agenda de hoje", "calendario", centro);
        c.setPreferredSize(new Dimension(400, 300));
        return c;
    }

    private JPanel grafico() throws Exception {
        var gr = new Ui.GraficoBarras();
        long[] v = ds.faturamentoSemana();
        String[] rot = new String[7];
        for (int i = 0; i < 7; i++) rot[i] = i == 6 ? "hoje" : LocalDate.now().minusDays(6 - i).format(DateTimeFormatter.ofPattern("EEE", Formatos.BR)).replace(".", "");
        gr.definir(v, rot);
        long total = 0;
        for (long x : v) total += x;
        var c = cartao("Faturamento — 7 dias", "dinheiro", gr);
        c.add(Ui.suave("Total: " + Formatos.moeda(total)), BorderLayout.SOUTH);
        return c;
    }

    private JPanel lista(List<Object[]> dados, String vazio, java.util.function.Function<Object[], String[]> texto) {
        var p = new JPanel(new GridLayout(0, 1, 0, 6));
        p.setOpaque(false);
        if (dados.isEmpty()) p.add(Ui.suave(vazio));
        for (var d : dados) {
            var t = texto.apply(d);
            var l = new JPanel(new BorderLayout());
            l.setOpaque(false);
            l.add(new JLabel(t[0]), BorderLayout.WEST);
            var dir = new JLabel(t[1]);
            dir.setFont(dir.getFont().deriveFont(Font.BOLD));
            l.add(dir, BorderLayout.EAST);
            p.add(l);
        }
        var wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(p, BorderLayout.NORTH);
        return wrap;
    }

    private JPanel comissoes() throws Exception {
        return cartao("Comissões a pagar", "percentual", lista(ds.comissoesPendentes(), "Nenhuma comissão pendente.",
            r -> new String[]{r[0].toString(), Formatos.moeda(((Number) r[1]).longValue())}));
    }

    private JPanel aniversariantes() throws Exception {
        return cartao("Aniversariantes do mês", "presente", lista(ds.aniversariantes(), "Nenhum aniversariante neste mês.",
            r -> new String[]{r[0].toString(), String.format("dia %02d", ((Number) r[1]).intValue())}));
    }
}
