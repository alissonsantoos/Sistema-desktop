package br.com.beautifulstudio.view;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.prefs.Preferences;

/** Paleta, estilos de botão/tabela e preferências visuais (tema e tamanho da fonte). */
public final class Tema {

    private Tema() {}

    public static Color ROSA, ROSA_SUAVE, FUNDO, TEXTO, SUPERFICIE, BORDA, SUAVE, SUCESSO, ALERTA, PERIGO, INFO;
    public static boolean escuro = prefs().getBoolean("escuro", false);

    private static Preferences prefs() { return Preferences.userNodeForPackage(Tema.class); }

    public static void alternar() { definirEscuro(!escuro); }

    public static void definirEscuro(boolean valor) {
        escuro = valor;
        prefs().putBoolean("escuro", escuro);
        instalar();
    }

    public static int fonte() { return prefs().getInt("fonte", 14); }
    public static void fonte(int n) { prefs().putInt("fonte", n); }

    public static Color cor(String claro, String dark) { return Color.decode(escuro ? dark : claro); }

    public static Color alfa(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    public static void paleta() {
        ROSA = cor("#A34D6C", "#E5A1BD");
        ROSA_SUAVE = cor("#F6E6EC", "#3D2E3B");
        FUNDO = cor("#F8F6F8", "#17151C");
        TEXTO = cor("#302B30", "#F4EAF0");
        SUPERFICIE = cor("#FFFFFF", "#26232D");
        BORDA = cor("#E7DCE2", "#514858");
        SUAVE = cor("#756871", "#B9AEBD");
        SUCESSO = cor("#2E7D5B", "#7CD1A6");
        ALERTA = cor("#A8650A", "#F2B866");
        PERIGO = cor("#B3304A", "#FF9DAE");
        INFO = cor("#3B6FB6", "#9EC1F2");
    }

    /** Cor da etiqueta de acordo com o código (status, tipo, perfil...). */
    public static Color corRotulo(String codigo) {
        return switch (codigo) {
            case "FINALIZADO", "PAGO", "ENTRADA", "ATIVO" -> SUCESSO;
            case "EM_ATENDIMENTO", "PENDENTE" -> ALERTA;
            case "CANCELADO", "SAIDA" -> PERIGO;
            case "AGENDADO", "FINANCEIRO" -> INFO;
            case "CONFIRMADO", "ADMIN" -> ROSA;
            default -> SUAVE;
        };
    }

    public static void instalar() {
        com.formdev.flatlaf.FlatLaf.setGlobalExtraDefaults(java.util.Map.of("@accentColor", escuro ? "#E5A1BD" : "#A34D6C"));
        if (escuro) com.formdev.flatlaf.FlatDarkLaf.setup(); else com.formdev.flatlaf.FlatLightLaf.setup();
        paleta();
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, fonte()));
        for (String k : new String[]{"Panel.background", "ScrollPane.background", "Viewport.background", "OptionPane.background"}) UIManager.put(k, FUNDO);
        for (String k : new String[]{"Table.background", "TextField.background", "PasswordField.background", "TextArea.background", "ComboBox.background", "Button.background"}) UIManager.put(k, SUPERFICIE);
        for (String k : new String[]{"Table.foreground", "TableHeader.foreground", "TextField.foreground", "PasswordField.foreground", "TextArea.foreground", "ComboBox.foreground", "CheckBox.foreground", "Label.foreground", "Button.foreground", "RadioButton.foreground"}) UIManager.put(k, TEXTO);
        UIManager.put("Button.arc", 24);
        UIManager.put("Button.margin", new Insets(8, 14, 8, 14));
        UIManager.put("TextField.margin", new Insets(7, 10, 7, 10));
        UIManager.put("PasswordField.margin", new Insets(7, 10, 7, 10));
        UIManager.put("Component.arc", 12);
        UIManager.put("TextComponent.arc", 20);
        UIManager.put("Component.focusColor", ROSA);
        UIManager.put("Component.borderColor", BORDA);
        UIManager.put("Button.borderColor", BORDA);
        UIManager.put("Table.selectionBackground", cor("#F2DCE6", "#634057"));
        UIManager.put("Table.selectionInactiveBackground", cor("#F2DCE6", "#634057"));
        UIManager.put("Table.selectionForeground", TEXTO);
        UIManager.put("Table.alternateRowColor", cor("#FCF9FB", "#2B2833"));
        UIManager.put("TableHeader.background", cor("#F3EAEF", "#413442"));
        UIManager.put("TableHeader.cellMargins", new Insets(4, 12, 4, 12));
        UIManager.put("Table.cellMargins", new Insets(2, 12, 2, 12));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", BORDA);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("TabbedPane.selectedBackground", SUPERFICIE);
        for (String k : new String[]{"Button", "TextField", "PasswordField", "ComboBox"}) UIManager.put(k + ".minimumHeight", 36);
    }

    public static boolean confirmar(Component parent, String mensagem, String acao) {
        return JOptionPane.showOptionDialog(parent, mensagem, "Beautiful Studio", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, new String[]{"Cancelar", acao}, "Cancelar") == 1;
    }

    public static JPanel cartao(LayoutManager layout) {
        var p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics gg) {
                var g = (Graphics2D) gg.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(SUPERFICIE);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g.setColor(BORDA);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g.dispose();
            }
        };
        p.setOpaque(false);
        return p;
    }

    public static void principal(JButton b) {
        b.putClientProperty("FlatLaf.style", "background:#A34D6C;foreground:#FFFFFF;hoverBackground:#8F415D;pressedBackground:#7A3750;focusedBackground:#A34D6C;disabledBackground:#D6BFC9;disabledText:#FFFFFF;borderWidth:0");
        b.setFont(b.getFont().deriveFont(Font.BOLD));
    }

    public static void perigo(JButton b) {
        b.setForeground(PERIGO);
    }

    public static void tabela(JTable t) {
        t.setRowHeight(42);
        t.setShowVerticalLines(false);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setFont(t.getFont().deriveFont(Font.BOLD));
        t.getTableHeader().setPreferredSize(new Dimension(0, 38));
        t.setDefaultRenderer(Object.class, new Celula());
        if (t.getTableHeader().getDefaultRenderer() instanceof DefaultTableCellRenderer h) h.setHorizontalAlignment(SwingConstants.LEFT);
    }

    public static void atalho(JComponent c, String tecla, Runnable r) {
        c.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(tecla), tecla);
        c.getActionMap().put(tecla, new AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { r.run(); }
        });
    }

    /** Renderizador: números à direita, valores com sinal coloridos e etiquetas de status. */
    private static final class Celula extends DefaultTableCellRenderer {
        private final PainelChip painelChip = new PainelChip();

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int row, int col) {
            if (v instanceof Formatos.Rotulo r) {
                painelChip.texto = r.texto();
                painelChip.cor = corRotulo(r.codigo());
                painelChip.setBackground(sel ? t.getSelectionBackground() : (row % 2 == 1 ? UIManager.getColor("Table.alternateRowColor") : t.getBackground()));
                return painelChip;
            }
            super.getTableCellRendererComponent(t, v, sel, false, row, col);
            setHorizontalAlignment(v instanceof Formatos.Numerico ? SwingConstants.RIGHT : SwingConstants.LEFT);
            if (v instanceof Formatos.Fluxo f) setForeground(f.entrada() ? SUCESSO : PERIGO);
            else if (!sel) setForeground(TEXTO);
            if (!sel) setBackground(row % 2 == 1 ? UIManager.getColor("Table.alternateRowColor") : t.getBackground());
            return this;
        }
    }

    /** Célula de etiqueta desenhada direto (não depende de layout). */
    private static final class PainelChip extends JPanel {
        String texto = "";
        Color cor = Color.GRAY;

        @Override protected void paintComponent(Graphics gg) {
            super.paintComponent(gg);
            var g = (Graphics2D) gg.create();
            int h = Ui.Chip.fonte().getSize() + 10;
            Ui.Chip.desenhar(g, 12, (getHeight() - h) / 2, h, texto, cor, Ui.Chip.fonte());
            g.dispose();
        }
    }
}
