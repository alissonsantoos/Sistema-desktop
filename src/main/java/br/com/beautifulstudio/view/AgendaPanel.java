package br.com.beautifulstudio.view;

import br.com.beautifulstudio.service.OperacaoService;

import javax.swing.*;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Agenda por dia, semana ou mês, com status, reagendamento e conflito de horários. */
public class AgendaPanel extends PainelTabela implements Criavel {

    private static final int C_HORARIO = 1, C_CLIENTE = 2, C_PROF = 3, C_SERVICO = 4, C_VALOR = 5, C_STATUS = 6;
    private record Opcao(long id, String nome) { public String toString() { return nome; } }
    private record Servico(long id, String nome, long valor, int minutos) {
        public String toString() { return nome + " — " + Formatos.moeda(valor) + " · " + minutos + " min"; }
    }

    private final OperacaoService op;
    private final boolean escreve;
    private final JComboBox<String> modo = Ui.combo("Dia", "Semana", "Mês", "Todos");
    private final JComboBox<String> prof = Ui.combo("Todos os profissionais");
    private final JComboBox<String> status = Ui.combo("Todos os status");
    private final JLabel rotuloPeriodo = new JLabel();
    private final JButton anterior = Ui.iconeBotao("esquerda", "Anterior");
    private final JButton proximo = Ui.iconeBotao("direita", "Próximo");
    private final JButton hoje = Ui.botao("Hoje", null);
    private final JButton novo = Ui.primario("Novo agendamento", "mais");
    private final JButton alterar = Ui.botao("Atualizar status", "check");
    private final JButton reagendar = Ui.botao("Reagendar", "calendario");
    private final Ui.Kpi kQtd = new Ui.Kpi("Atendimentos", "calendario", Tema.INFO);
    private final Ui.Kpi kPrev = new Ui.Kpi("Previsto", "dinheiro", Tema.ALERTA);
    private final Ui.Kpi kReal = new Ui.Kpi("Recebido", "check", Tema.SUCESSO);
    private LocalDate ref = LocalDate.now();
    private boolean carregando;

    public AgendaPanel(OperacaoService op) {
        super("Agenda", "calendario", new String[]{"ID", "Horário", "Cliente", "Profissional", "Serviço", "Valor", "Status"}, "Buscar cliente, serviço...");
        setName("agenda");
        this.op = op;
        escreve = op.podeEscrever("Agenda");
        var nav = new Ui.Linha(false);
        rotuloPeriodo.setFont(rotuloPeriodo.getFont().deriveFont(Font.BOLD));
        rotuloPeriodo.setPreferredSize(new Dimension(190, 24));
        rotuloPeriodo.setHorizontalAlignment(SwingConstants.CENTER);
        nav.add(anterior);
        nav.add(rotuloPeriodo);
        nav.add(proximo);
        nav.add(hoje);
        filtros.add(modo);
        filtros.add(nav);
        filtros.add(prof);
        filtros.add(status);
        for (String s : new String[]{"AGENDADO", "CONFIRMADO", "EM_ATENDIMENTO", "FINALIZADO", "CANCELADO", "NAO_COMPARECEU"}) status.addItem(Formatos.texto(s));
        if (escreve) { acoes.add(novo); acoes.add(alterar); acoes.add(reagendar); }
        acoes.add(botaoExportar());
        inserirKpis(Ui.linhaKpis(kQtd, kPrev, kReal));

        modo.addActionListener(e -> { ref = LocalDate.now(); ordenar(); atualizar(); });
        prof.addActionListener(e -> { if (!carregando) atualizar(); });
        status.addActionListener(e -> atualizar());
        anterior.addActionListener(e -> mover(-1));
        proximo.addActionListener(e -> mover(1));
        hoje.addActionListener(e -> { ref = LocalDate.now(); atualizar(); });
        novo.addActionListener(e -> novo());
        alterar.addActionListener(e -> alterarStatus());
        reagendar.addActionListener(e -> reagendar());
        acaoPadrao(this::alterarStatus);
        Tema.atalho(this, "ctrl N", this::novo);
        larguras(170, 180, 150, 170, 90, 130);
        ordenar();
        recarregar();
    }

    private void ordenar() {
        boolean todos = modo.getSelectedItem().equals("Todos");
        sorter.setSortKeys(List.of(new RowSorter.SortKey(0, todos ? SortOrder.DESCENDING : SortOrder.ASCENDING)));
    }

    private void mover(int dir) {
        switch ((String) modo.getSelectedItem()) {
            case "Dia" -> ref = ref.plusDays(dir);
            case "Semana" -> ref = ref.plusWeeks(dir);
            case "Mês" -> ref = ref.plusMonths(dir);
            default -> { }
        }
        atualizar();
    }

    private LocalDate[] intervalo() {
        return switch ((String) modo.getSelectedItem()) {
            case "Dia" -> new LocalDate[]{ref, ref};
            case "Semana" -> new LocalDate[]{ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)), ref.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))};
            case "Mês" -> new LocalDate[]{ref.withDayOfMonth(1), ref.with(TemporalAdjusters.lastDayOfMonth())};
            default -> null;
        };
    }

    private String textoPeriodo() {
        var i = intervalo();
        if (i == null) return "Todo o histórico";
        return switch ((String) modo.getSelectedItem()) {
            case "Dia" -> {
                String s = ref.format(DateTimeFormatter.ofPattern("EEE, dd 'de' MMM", Formatos.BR));
                yield ref.equals(LocalDate.now()) ? "Hoje · " + ref.format(Formatos.DIA_MES) : s;
            }
            case "Semana" -> i[0].format(Formatos.DIA_MES) + " – " + i[1].format(Formatos.DIA_MES);
            default -> ref.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Formatos.BR));
        };
    }

    @Override protected void filtrosExtras(List<RowFilter<Object, Object>> lista) {
        var iv = intervalo();
        boolean todos = iv == null;
        for (var b : new JComponent[]{anterior, proximo, hoje}) b.setVisible(!todos);
        rotuloPeriodo.setText(textoPeriodo());
        if (iv != null) {
            lista.add(new RowFilter<>() {
                @Override public boolean include(Entry<? extends Object, ? extends Object> e) {
                    LocalDate d = ((Formatos.Horario) e.getValue(C_HORARIO)).inicio().toLocalDate();
                    return !d.isBefore(iv[0]) && !d.isAfter(iv[1]);
                }
            });
        }
        if (prof.getSelectedIndex() > 0) lista.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote((String) prof.getSelectedItem()) + "$", C_PROF));
        if (status.getSelectedIndex() > 0) {
            int idx = status.getSelectedIndex();
            String[] codigos = {"AGENDADO", "CONFIRMADO", "EM_ATENDIMENTO", "FINALIZADO", "CANCELADO", "NAO_COMPARECEU"};
            String alvo = codigos[idx - 1];
            lista.add(new RowFilter<>() {
                @Override public boolean include(Entry<? extends Object, ? extends Object> e) {
                    return ((Formatos.Rotulo) e.getValue(C_STATUS)).codigo().equals(alvo);
                }
            });
        }
    }

    @Override protected void resumir() {
        int n = 0, feitos = 0;
        long previsto = 0, recebido = 0;
        for (int i = 0; i < tabela.getRowCount(); i++) {
            int m = tabela.convertRowIndexToModel(i);
            String cod = ((Formatos.Rotulo) model.getValueAt(m, C_STATUS)).codigo();
            long v = ((Formatos.Moeda) model.getValueAt(m, C_VALOR)).centavos();
            if (cod.equals("CANCELADO") || cod.equals("NAO_COMPARECEU")) continue;
            n++;
            previsto += v;
            if (cod.equals("FINALIZADO")) { feitos++; recebido += v; }
        }
        kQtd.definir(String.valueOf(n), feitos + " finalizado(s)");
        kPrev.definir(Formatos.moeda(previsto), "sem cancelados");
        kReal.definir(Formatos.moeda(recebido), "atendimentos finalizados");
    }

    @Override protected String vazioTitulo() { return "Nenhum agendamento ainda"; }
    @Override protected String vazioSub() { return "Cadastre clientes, profissionais e serviços e comece a agendar."; }
    @Override protected String vazioAcao() { return escreve ? "Novo agendamento" : null; }
    @Override protected void aoClicarVazio() { novo(); }

    @Override protected void selecaoMudou() {
        if (alterar == null) return;
        String s = status();
        alterar.setEnabled(s != null && !OperacaoService.proximos(s).isEmpty());
        reagendar.setEnabled(s != null && (s.equals("AGENDADO") || s.equals("CONFIRMADO")));
    }

    private String status() {
        var v = valorSelecionado(C_STATUS);
        return v == null ? null : ((Formatos.Rotulo) v).codigo();
    }

    private void recarregar() {
        try {
            carregando = true;
            String atual = (String) prof.getSelectedItem();
            var nomes = new java.util.TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
            var rows = new ArrayList<Object[]>();
            for (var r : op.listar("Agenda")) {
                nomes.add(r[4].toString());
                rows.add(new Object[]{((Number) r[0]).longValue(), new Formatos.Horario(LocalDateTime.parse(r[1].toString()), LocalDateTime.parse(r[2].toString())),
                    r[3], r[4], r[5], new Formatos.Moeda(((Number) r[6]).longValue()), Formatos.Rotulo.de(r[7].toString())});
            }
            prof.removeAllItems();
            prof.addItem("Todos os profissionais");
            nomes.forEach(prof::addItem);
            prof.setSelectedItem(atual != null && nomes.contains(atual) ? atual : "Todos os profissionais");
            carregando = false;
            linhas(rows);
        } catch (Exception e) {
            carregando = false;
            Dialogos.erro(this, e);
        }
    }

    private static <T> JComboBox<T> comboDe(List<T> itens) {
        var b = new JComboBox<T>();
        itens.forEach(b::addItem);
        return b;
    }

    private static String sugestaoHora() {
        var agora = LocalTime.now().plusMinutes(30);
        int m = agora.getMinute() < 30 ? 0 : 30;
        var h = agora.withMinute(m).withSecond(0).withNano(0);
        if (agora.getMinute() >= 30) h = h.plusMinutes(30);
        return h.toString();
    }

    private static LocalDateTime lerDataHora(String data, String hora) {
        try {
            var d = LocalDate.parse(data.trim(), DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT));
            return LocalDateTime.of(d, LocalTime.parse(hora.trim(), DateTimeFormatter.ofPattern("HH:mm")));
        } catch (java.time.DateTimeException e) {
            throw new IllegalArgumentException("Informe data (DD/MM/AAAA) e hora (HH:mm) válidas.");
        }
    }

    @Override public void novo() { novoPara(null, null); }

    /** Linha de procedimento no formulário de agendamento. */
    private record Linha(JComboBox<Servico> servico, JComboBox<Opcao> profissional, JPanel painel) {}

    private void novoPara(Opcao clienteInicial, LocalDateTime inicioInicial) {
        if (!escreve) return;
        try {
            var clientes = new ArrayList<Opcao>();
            for (var r : op.opcoes("Clientes")) clientes.add(new Opcao(((Number) r[0]).longValue(), r[1].toString()));
            var profs = new ArrayList<Opcao>();
            for (var r : op.opcoes("Profissionais")) profs.add(new Opcao(((Number) r[0]).longValue(), r[1].toString()));
            var servs = new ArrayList<Servico>();
            for (var r : op.servicos()) servs.add(new Servico(((Number) r[0]).longValue(), r[1].toString(), ((Number) r[2]).longValue(), ((Number) r[3]).intValue()));
            if (clientes.isEmpty() || profs.isEmpty() || servs.isEmpty()) {
                var faltam = new ArrayList<String>();
                if (clientes.isEmpty()) faltam.add("clientes");
                if (profs.isEmpty()) faltam.add("profissionais");
                if (servs.isEmpty()) faltam.add("serviços");
                JOptionPane.showMessageDialog(this, "Para agendar, cadastre antes: " + String.join(", ", faltam) + ".", "Cadastros pendentes", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            var cl = comboDe(clientes);
            if (clienteInicial != null) clientes.stream().filter(o -> o.id() == clienteInicial.id()).findFirst().ifPresent(cl::setSelectedItem);
            var dataInicial = inicioInicial != null ? inicioInicial.toLocalDate() : ref;
            String horaInicial = inicioInicial != null ? inicioInicial.toLocalTime().toString() : sugestaoHora();
            var data = new JTextField(8);
            var hora = new JTextField(5);
            Campos.mascara(data, "data");
            Campos.mascara(hora, "hora");
            data.setText(dataInicial.format(Formatos.DATA));
            hora.setText(horaInicial);

            var linhas = new ArrayList<Linha>();
            var painelLinhas = new JPanel();
            painelLinhas.setLayout(new BoxLayout(painelLinhas, BoxLayout.Y_AXIS));
            painelLinhas.setOpaque(false);
            var simultaneo = new JCheckBox("Atendimentos ao mesmo tempo (com profissionais diferentes)");
            var continuar = new JCheckBox("Agendar mais procedimentos para este cliente ao salvar");
            for (var cb : new JCheckBox[]{simultaneo, continuar}) cb.setOpaque(false);
            var info = new JLabel(" ");
            info.setForeground(Tema.SUAVE);

            Runnable calc = () -> {
                simultaneo.setVisible(linhas.size() > 1);
                try {
                    var ini = lerDataHora(data.getText(), hora.getText());
                    var cursor = ini;
                    var fimGeral = ini;
                    long total = 0;
                    for (var l : linhas) {
                        var s = (Servico) l.servico().getSelectedItem();
                        var fim = cursor.plusMinutes(s.minutos());
                        if (fim.isAfter(fimGeral)) fimGeral = fim;
                        if (!simultaneo.isSelected()) cursor = fim;
                        total += s.valor();
                    }
                    String aviso = ini.isBefore(LocalDateTime.now()) ? "  ⚠ horário no passado" : "";
                    info.setText(linhas.size() + " procedimento(s) · término às " + fimGeral.toLocalTime() + " · total " + Formatos.moeda(total) + aviso);
                } catch (RuntimeException ex) {
                    info.setText("Informe data e hora válidas.");
                }
            };
            var dl = new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent e) { calc.run(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { calc.run(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { calc.run(); }
            };
            data.getDocument().addDocumentListener(dl);
            hora.getDocument().addDocumentListener(dl);
            simultaneo.addActionListener(e -> calc.run());

            Runnable[] adicionar = new Runnable[1];
            adicionar[0] = () -> {
                var se = comboDe(servs);
                var pr = comboDe(profs);
                if (!linhas.isEmpty()) pr.setSelectedIndex(((JComboBox<?>) linhas.get(linhas.size() - 1).profissional()).getSelectedIndex());
                var remover = Ui.iconeBotao("x", "Remover procedimento");
                var painel = new JPanel(new GridBagLayout());
                painel.setOpaque(false);
                var g = new GridBagConstraints();
                g.fill = GridBagConstraints.HORIZONTAL;
                g.insets = new Insets(linhas.isEmpty() ? 0 : 6, 0, 0, 6);
                g.gridx = 0; g.weightx = 0.6; painel.add(se, g);
                g.gridx = 1; g.weightx = 0.4; painel.add(pr, g);
                g.gridx = 2; g.weightx = 0; g.insets = new Insets(linhas.isEmpty() ? 0 : 6, 0, 0, 0); painel.add(remover, g);
                var linha = new Linha(se, pr, painel);
                linhas.add(linha);
                painel.setAlignmentX(Component.LEFT_ALIGNMENT);
                painelLinhas.add(painel);
                se.addActionListener(e -> calc.run());
                remover.addActionListener(e -> {
                    if (linhas.size() <= 1) return;
                    linhas.remove(linha);
                    painelLinhas.remove(painel);
                    remover.getParent();
                    painelLinhas.revalidate();
                    calc.run();
                });
                painelLinhas.revalidate();
                var janela = SwingUtilities.getWindowAncestor(painelLinhas);
                if (janela != null) janela.pack();
                calc.run();
            };
            adicionar[0].run();
            var maisProc = Ui.botao("Adicionar procedimento", "mais");
            maisProc.addActionListener(e -> adicionar[0].run());
            var linhaMais = new Ui.Linha(false);
            linhaMais.add(maisProc);

            var f = new Ui.Form().campo("Cliente", cl).campos("Data", data, "Hora de início", hora)
                .campo("Procedimentos (serviço e profissional)", painelLinhas).extra(linhaMais).extra(simultaneo).extra(info).extra(continuar);
            boolean ok = Dialogos.formulario(this, "Novo agendamento", null, f.pronto(560), "Agendar", () -> {
                var itens = new ArrayList<OperacaoService.Item>();
                for (var l : linhas) itens.add(new OperacaoService.Item(((Opcao) l.profissional().getSelectedItem()).id(), ((Servico) l.servico().getSelectedItem()).id()));
                op.agendarVarios(((Opcao) cl.getSelectedItem()).id(), itens,
                    lerDataHora(data.getText(), hora.getText()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), simultaneo.isSelected() && linhas.size() > 1);
            });
            if (ok) {
                var ini = lerDataHora(data.getText(), hora.getText());
                if (!modo.getSelectedItem().equals("Todos")) ref = ini.toLocalDate();
                recarregar();
                Dialogos.aviso(this, linhas.size() > 1 ? linhas.size() + " procedimentos agendados." : "Agendamento criado.");
                if (continuar.isSelected()) {
                    int min = 0;
                    for (var l : linhas) {
                        int m = ((Servico) l.servico().getSelectedItem()).minutos();
                        min = simultaneo.isSelected() ? Math.max(min, m) : min + m;
                    }
                    var proximo = ini.plusMinutes(min);
                    var cliente = (Opcao) cl.getSelectedItem();
                    SwingUtilities.invokeLater(() -> novoPara(cliente, proximo));
                }
            }
        } catch (Exception e) {
            Dialogos.erro(this, e);
        }
    }

    private void alterarStatus() {
        Object id = idSelecionado();
        String atual = status();
        if (id == null || atual == null || !escreve) return;
        var proximos = OperacaoService.proximos(atual);
        if (proximos.isEmpty()) return;
        int m = linhaModelo();
        long valor = ((Formatos.Moeda) model.getValueAt(m, C_VALOR)).centavos();
        var grupo = new ButtonGroup();
        var radios = new ArrayList<JRadioButton>();
        var corpo = new JPanel(new GridLayout(0, 1, 0, 4));
        corpo.setOpaque(false);
        corpo.add(Ui.suave(model.getValueAt(m, C_CLIENTE) + " · " + model.getValueAt(m, C_SERVICO) + " · " + Formatos.moeda(valor)));
        for (String p : proximos) {
            var r = new JRadioButton(Formatos.acaoStatus(p));
            r.setActionCommand(p);
            r.setOpaque(false);
            grupo.add(r);
            radios.add(r);
            corpo.add(r);
        }
        radios.get(0).setSelected(true);
        var forma = new JComboBox<>(new String[]{"Pix", "Dinheiro", "Débito", "Crédito"});
        var codForma = new String[]{"PIX", "DINHEIRO", "DEBITO", "CREDITO"};
        var linhaForma = new JPanel(new BorderLayout(10, 0));
        linhaForma.setOpaque(false);
        linhaForma.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        linhaForma.add(new JLabel("Forma de pagamento"), BorderLayout.WEST);
        linhaForma.add(forma);
        corpo.add(linhaForma);
        Runnable ajustar = () -> linhaForma.setVisible("FINALIZADO".equals(grupo.getSelection().getActionCommand()));
        radios.forEach(r -> r.addActionListener(e -> ajustar.run()));
        ajustar.run();
        corpo.setPreferredSize(new Dimension(420, corpo.getPreferredSize().height + 10));
        boolean ok = Dialogos.formulario(this, "Atualizar status", "Atual: " + Formatos.texto(atual), corpo, "Aplicar", () ->
            op.status(((Number) id).longValue(), grupo.getSelection().getActionCommand(), codForma[forma.getSelectedIndex()]));
        if (ok) {
            recarregar();
            Dialogos.aviso(this, "Status atualizado.");
        }
    }

    private void reagendar() {
        Object id = idSelecionado();
        if (id == null || !escreve) return;
        int m = linhaModelo();
        var h = (Formatos.Horario) model.getValueAt(m, C_HORARIO);
        var data = new JTextField(h.inicio().format(Formatos.DATA), 8);
        var hora = new JTextField(h.inicio().toLocalTime().toString(), 5);
        Campos.mascara(data, "data");
        Campos.mascara(hora, "hora");
        data.setText(h.inicio().format(Formatos.DATA));
        hora.setText(h.inicio().toLocalTime().toString());
        var f = new Ui.Form().extra(Ui.suave(model.getValueAt(m, C_CLIENTE) + " · " + model.getValueAt(m, C_SERVICO) + " com " + model.getValueAt(m, C_PROF)))
            .campos("Nova data", data, "Nova hora", hora);
        boolean ok = Dialogos.formulario(this, "Reagendar", "Atual: " + h, f.pronto(420), "Reagendar", () ->
            op.reagendar(((Number) id).longValue(), lerDataHora(data.getText(), hora.getText()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))));
        if (ok) {
            if (!modo.getSelectedItem().equals("Todos")) ref = lerDataHora(data.getText(), hora.getText()).toLocalDate();
            recarregar();
            Dialogos.aviso(this, "Atendimento reagendado.");
        }
    }
}
