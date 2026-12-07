package br.com.beautifulstudio.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Base das telas de lista: título, ações, indicadores, filtros, tabela com estado vazio,
 * busca sem acento, exportação CSV e impressão. A coluna 0 do modelo guarda o ID e fica oculta.
 */
public abstract class PainelTabela extends JPanel {

    protected final DefaultTableModel model;
    protected final JTable tabela;
    protected final TableRowSorter<DefaultTableModel> sorter;
    protected final JPanel acoes = new Ui.Linha(true);
    protected final JPanel filtros = new Ui.Linha(false);
    protected final JTextField busca;
    private final JLabel contador = new JLabel();
    private JLabel tituloLabel;
    private final JPanel topo = new JPanel();
    private final CardLayout cartas = new CardLayout();
    private final JPanel centro = new JPanel(cartas);
    private final JLabel vazioTitulo = new JLabel("", SwingConstants.CENTER);
    private final JLabel vazioSub = new JLabel("", SwingConstants.CENTER);
    private final JButton vazioBotao = Ui.primario("", null);

    protected PainelTabela(String titulo, String icone, String[] colunas, String dicaBusca) {
        super(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        model = new DefaultTableModel(colunas, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabela = new JTable(model);
        Tema.tabela(tabela);
        tabela.setAutoCreateRowSorter(true);
        sorter = (TableRowSorter<DefaultTableModel>) tabela.getRowSorter();
        tabela.removeColumn(tabela.getColumnModel().getColumn(0));

        var cabecalho = new JPanel(new BorderLayout(12, 0));
        var t = Ui.titulo(titulo, icone);
        tituloLabel = t;
        contador.setForeground(Tema.SUAVE);
        var esquerda = new Ui.Linha(false);
        esquerda.add(t);
        esquerda.add(Box.createHorizontalStrut(6));
        esquerda.add(contador);
        cabecalho.add(esquerda, BorderLayout.WEST);
        cabecalho.add(acoes, BorderLayout.EAST);

        busca = Ui.busca(dicaBusca, 20);
        filtros.add(busca);
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.add(cabecalho);
        topo.add(Box.createVerticalStrut(14));
        topo.add(filtros);
        for (var c : new JComponent[]{cabecalho, filtros}) c.setAlignmentX(LEFT_ALIGNMENT);
        add(topo, BorderLayout.NORTH);

        var scroll = new JScrollPane(tabela);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        scroll.getViewport().setBackground(Tema.SUPERFICIE);
        centro.add(scroll, "tabela");
        var vazio = new JPanel(new GridBagLayout());
        vazio.setBackground(Tema.SUPERFICIE);
        vazio.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        var caixa = new JPanel(new GridLayout(0, 1, 0, 6));
        caixa.setOpaque(false);
        var ic = new JLabel(Icones.de(icone, 44), SwingConstants.CENTER);
        ic.setForeground(Tema.alfa(Tema.SUAVE, 150));
        vazioTitulo.setFont(vazioTitulo.getFont().deriveFont(Font.BOLD, 17f));
        vazioSub.setForeground(Tema.SUAVE);
        var bw = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 8));
        bw.setOpaque(false);
        bw.add(vazioBotao);
        for (var c : new Component[]{ic, vazioTitulo, vazioSub, bw}) caixa.add(c);
        vazio.add(caixa);
        centro.add(vazio, "vazio");
        add(centro);

        busca.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { atualizar(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { atualizar(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { atualizar(); }
        });
        Tema.atalho(this, "ctrl F", () -> busca.requestFocusInWindow());
        tabela.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) selecaoMudou(); });
    }

    /** Para uso embutido em outra tela que já mostra o título. */
    protected final void semTitulo() { tituloLabel.setVisible(false); }

    // ---------- ganchos para as telas ----------
    protected void selecaoMudou() {}
    protected void filtrosExtras(List<RowFilter<Object, Object>> lista) {}
    protected void resumir() {}
    protected String vazioTitulo() { return "Nada por aqui ainda"; }
    protected String vazioSub() { return ""; }
    protected String vazioAcao() { return null; }
    protected void aoClicarVazio() {}

    /** Ação executada com duplo clique ou Enter na tabela. */
    protected final void acaoPadrao(Runnable r) {
        tabela.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabela.rowAtPoint(e.getPoint()) >= 0) r.run();
            }
        });
        tabela.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "padrao");
        tabela.getActionMap().put("padrao", new AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { if (tabela.getSelectedRow() >= 0) r.run(); }
        });
    }

    protected final void acaoTecla(String tecla, Runnable r) {
        tabela.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(tecla), tecla);
        tabela.getActionMap().put(tecla, new AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { if (tabela.getSelectedRow() >= 0) r.run(); }
        });
    }

    protected final void inserirKpis(JComponent kpis) {
        kpis.setAlignmentX(LEFT_ALIGNMENT);
        topo.add(kpis, 2);
        topo.add(Box.createVerticalStrut(14), 3);
        topo.add(Box.createVerticalStrut(0), 2);
    }

    // ---------- dados ----------
    protected final void linhas(List<Object[]> rows) {
        Object id = idSelecionado();
        model.setRowCount(0);
        for (var r : rows) model.addRow(r);
        if (id != null) selecionarId(id);
        alinharCabecalhos();
        atualizar();
    }

    private void alinharCabecalhos() {
        if (model.getRowCount() == 0) return;
        var base = tabela.getTableHeader().getDefaultRenderer();
        for (int i = 0; i < tabela.getColumnCount(); i++) {
            var col = tabela.getColumnModel().getColumn(i);
            int alinhamento = model.getValueAt(0, col.getModelIndex()) instanceof Formatos.Numerico ? SwingConstants.RIGHT : SwingConstants.LEFT;
            col.setHeaderRenderer((t, v, sel, foco, r, c) -> {
                var comp = base.getTableCellRendererComponent(t, v, sel, foco, r, c);
                if (comp instanceof JLabel l) l.setHorizontalAlignment(alinhamento);
                return comp;
            });
        }
    }

    protected final void atualizar() {
        var lista = new ArrayList<RowFilter<Object, Object>>();
        String q = sem(busca.getText().trim());
        if (!q.isEmpty()) {
            lista.add(new RowFilter<>() {
                @Override public boolean include(Entry<? extends Object, ? extends Object> e) {
                    for (int i = 1; i < e.getValueCount(); i++) if (sem(e.getStringValue(i)).contains(q)) return true;
                    return false;
                }
            });
        }
        filtrosExtras(lista);
        sorter.setRowFilter(lista.isEmpty() ? null : RowFilter.andFilter(lista));
        int n = tabela.getRowCount();
        contador.setText(n + (n == 1 ? " registro" : " registros"));
        if (n == 0) {
            boolean semDados = model.getRowCount() == 0;
            vazioTitulo.setText(semDados ? vazioTitulo() : "Nenhum resultado");
            vazioSub.setText(semDados ? vazioSub() : "Ajuste a busca ou os filtros para ver mais registros.");
            String acao = vazioAcao();
            vazioBotao.setVisible(semDados && acao != null);
            if (acao != null) vazioBotao.setText(acao);
            for (var l : vazioBotao.getActionListeners()) vazioBotao.removeActionListener(l);
            vazioBotao.addActionListener(e -> aoClicarVazio());
            cartas.show(centro, "vazio");
        } else {
            cartas.show(centro, "tabela");
        }
        resumir();
        selecaoMudou();
    }

    public static String sem(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    protected final int linhaModelo() {
        int i = tabela.getSelectedRow();
        return i < 0 ? -1 : tabela.convertRowIndexToModel(i);
    }

    protected final Object idSelecionado() {
        int m = linhaModelo();
        return m < 0 ? null : model.getValueAt(m, 0);
    }

    protected final Object valorSelecionado(int colunaModelo) {
        int m = linhaModelo();
        return m < 0 ? null : model.getValueAt(m, colunaModelo);
    }

    protected final void selecionarId(Object id) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (model.getValueAt(i, 0).equals(id)) {
                int v = tabela.convertRowIndexToView(i);
                if (v >= 0) tabela.setRowSelectionInterval(v, v);
                return;
            }
        }
    }

    protected final void larguras(int... pesos) {
        for (int i = 0; i < pesos.length && i < tabela.getColumnCount(); i++) tabela.getColumnModel().getColumn(i).setPreferredWidth(pesos[i]);
    }

    /** Percorre as linhas visíveis (já filtradas/ordenadas) e entrega o índice do modelo. */
    protected final void paraCadaVisivel(java.util.function.IntConsumer c) {
        for (int i = 0; i < tabela.getRowCount(); i++) c.accept(tabela.convertRowIndexToModel(i));
    }

    // ---------- exportação ----------
    protected final JButton botaoExportar() {
        return Ui.menuBotao("Exportar", "baixar", new String[]{"Exportar CSV (planilha)", "Imprimir lista"}, new Runnable[]{this::exportarCsv, this::imprimir});
    }

    private static String csv(Object v) {
        String s = v instanceof Formatos.Numerico n ? n.csv() : String.valueOf(v);
        if (s.matches("^[=+@\\-].*") && !(v instanceof Formatos.Numerico)) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private void exportarCsv() {
        try {
            var f = new JFileChooser();
            f.setSelectedFile(new java.io.File(getName() + "-" + java.time.LocalDate.now() + ".csv"));
            if (f.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            var p = f.getSelectedFile().toPath();
            if (Files.exists(p) && !Tema.confirmar(this, "O arquivo já existe. Substituir?", "Substituir")) return;
            var b = new StringBuilder("\uFEFF");
            for (int j = 0; j < tabela.getColumnCount(); j++) b.append(j > 0 ? ";" : "").append(csv(tabela.getColumnName(j)));
            b.append("\r\n");
            for (int i = 0; i < tabela.getRowCount(); i++) {
                for (int j = 0; j < tabela.getColumnCount(); j++) b.append(j > 0 ? ";" : "").append(csv(tabela.getValueAt(i, j)));
                b.append("\r\n");
            }
            Files.writeString(p, b, StandardCharsets.UTF_8);
            Dialogos.aviso(this, "Arquivo exportado.");
        } catch (Exception e) {
            Dialogos.erro(this, e);
        }
    }

    private void imprimir() {
        try {
            tabela.print();
        } catch (Exception e) {
            Dialogos.erro(this, e);
        }
    }
}
