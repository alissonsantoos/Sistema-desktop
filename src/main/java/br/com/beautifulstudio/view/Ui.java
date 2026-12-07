package br.com.beautifulstudio.view;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** Componentes visuais reutilizáveis. */
public final class Ui {

    private Ui() {}

    public static JLabel titulo(String texto, String icone) {
        var l = new JLabel(texto, Icones.de(icone, 26), SwingConstants.LEFT);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 24f));
        l.setIconTextGap(12);
        l.setForeground(Tema.TEXTO);
        l.setIcon(Icones.de(icone, 26));
        return l;
    }

    public static JLabel secao(String texto) {
        var l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 16f));
        return l;
    }

    public static JLabel suave(String texto) {
        var l = new JLabel(texto);
        l.setForeground(Tema.SUAVE);
        return l;
    }

    public static JButton botao(String texto, String icone) {
        var b = new JButton(texto);
        if (icone != null) { b.setIcon(Icones.de(icone, 18)); b.setIconTextGap(8); }
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton primario(String texto, String icone) {
        var b = botao(texto, icone);
        Tema.principal(b);
        return b;
    }

    public static JButton iconeBotao(String icone, String dica) {
        var b = botao(null, icone);
        b.setToolTipText(dica);
        b.getAccessibleContext().setAccessibleName(dica);
        b.putClientProperty("FlatLaf.style", "arc:999;borderWidth:0;background:null;margin:6,6,6,6");
        b.setContentAreaFilled(false);
        return b;
    }

    public static JTextField busca(String dica, int colunas) {
        var f = new JTextField(colunas);
        f.putClientProperty("JTextField.placeholderText", dica);
        f.putClientProperty("JTextField.leadingIcon", Icones.de("buscar", 16));
        f.putClientProperty("JTextField.showClearButton", true);
        Campos.limite(f, 60);
        return f;
    }

    public static JComboBox<String> combo(String... itens) {
        var c = new JComboBox<>(itens);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return c;
    }

    /** Botão que abre um menu com ações. */
    public static JButton menuBotao(String texto, String icone, String[] nomes, Runnable[] acoes) {
        var b = botao(texto, icone);
        var menu = new JPopupMenu();
        for (int i = 0; i < nomes.length; i++) {
            var item = new JMenuItem(nomes[i]);
            Runnable r = acoes[i];
            item.addActionListener(e -> r.run());
            menu.add(item);
        }
        b.addActionListener(e -> menu.show(b, 0, b.getHeight() + 2));
        return b;
    }

    /** Faixa horizontal sem margens externas: itens separados por 8 px; opcionalmente alinhada à direita. */
    public static final class Linha extends JPanel {
        private final boolean direita;

        public Linha(boolean direita) {
            this.direita = direita;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
            if (direita) super.add(Box.createHorizontalGlue());
        }

        @Override public Dimension getMaximumSize() { return direita ? super.getMaximumSize() : getPreferredSize(); }

        @Override public Component add(Component c) {
            if (getComponentCount() > (direita ? 1 : 0)) super.add(Box.createHorizontalStrut(8));
            if (c instanceof JComponent j) j.setAlignmentY(0.5f);
            return super.add(c);
        }
    }

    /** Etiqueta arredondada (status, perfil). */
    public static final class Chip extends JComponent {
        public static Font fonte() { return UIManager.getFont("defaultFont").deriveFont(Font.BOLD, Math.max(11f, Tema.fonte() - 2f)); }

        /** Desenha a etiqueta com o canto superior esquerdo em (x, y); retorna a largura usada. */
        public static int desenhar(Graphics2D g, int x, int y, int h, String texto, Color cor, Font f) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(f);
            var fm = g.getFontMetrics();
            int w = fm.stringWidth(texto) + 22;
            g.setColor(Tema.alfa(cor, Tema.escuro ? 55 : 38));
            g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
            g.setColor(cor);
            g.drawString(texto, x + 11, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            return w;
        }

        private String texto = "";
        private Color cor = Color.GRAY;

        public Chip() { setFont(fonte()); }

        public Chip(String texto, Color cor) { this(); definir(texto, cor); }

        public void definir(String t, Color c) {
            texto = t;
            cor = c;
            revalidate();
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            var fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(texto) + 22, fm.getHeight() + 6);
        }

        @Override protected void paintComponent(Graphics gg) {
            var g = (Graphics2D) gg.create();
            desenhar(g, 0, 0, getHeight(), texto, cor, getFont());
            g.dispose();
        }
    }

    /** Círculo com a inicial do usuário. */
    public static final class Avatar extends JComponent {
        private final String inicial;
        private final int d;

        public Avatar(String nome, int diametro) {
            inicial = nome == null || nome.isBlank() ? "?" : nome.trim().substring(0, 1).toUpperCase();
            d = diametro;
            setPreferredSize(new Dimension(d, d));
            setMinimumSize(new Dimension(d, d));
            setMaximumSize(new Dimension(d, d));
        }

        @Override protected void paintComponent(Graphics gg) {
            var g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.decode("#A34D6C"));
            g.fillOval(0, 0, d - 1, d - 1);
            g.setColor(Color.WHITE);
            g.setFont(getFont().deriveFont(Font.BOLD, d * 0.42f));
            var fm = g.getFontMetrics();
            g.drawString(inicial, (d - fm.stringWidth(inicial)) / 2, (d - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    /** Indicador numérico com ícone. */
    public static final class Kpi extends JPanel {
        private final JLabel valor = new JLabel(" ");
        private final JLabel nota = new JLabel(" ");
        private final Color destaque;
        private final String icone;

        public Kpi(String rotulo, String icone, Color destaque) {
            super(new BorderLayout(12, 0));
            this.destaque = destaque;
            this.icone = icone;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            var badge = new JComponent() {
                { setPreferredSize(new Dimension(44, 44)); }
                @Override protected void paintComponent(Graphics gg) {
                    var g = (Graphics2D) gg.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(Tema.alfa(destaque, 36));
                    g.fillOval(0, 0, 43, 43);
                    var ic = Icones.de(icone, 22);
                    setForeground(destaque);
                    ic.paintIcon(this, g, 11, 11);
                    g.dispose();
                }
            };
            var textos = new JPanel(new GridLayout(3, 1, 0, 0));
            textos.setOpaque(false);
            var r = suave(rotulo);
            r.setFont(r.getFont().deriveFont(Math.max(11f, Tema.fonte() - 2f)));
            valor.setFont(valor.getFont().deriveFont(Font.BOLD, 21f));
            nota.setForeground(Tema.SUAVE);
            nota.setFont(nota.getFont().deriveFont(Math.max(11f, Tema.fonte() - 2f)));
            textos.add(r);
            textos.add(valor);
            textos.add(nota);
            add(badge, BorderLayout.WEST);
            add(textos);
        }

        public void definir(String v, String n) {
            valor.setText(v);
            nota.setText(n == null || n.isBlank() ? " " : n);
        }

        @Override protected void paintComponent(Graphics gg) {
            var g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Tema.SUPERFICIE);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.setColor(Tema.BORDA);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.dispose();
        }
    }

    /** Linha de cartões de indicadores com largura igual. */
    public static JPanel linhaKpis(Kpi... kpis) {
        var p = new JPanel(new GridLayout(1, kpis.length, 12, 0));
        p.setOpaque(false);
        for (var k : kpis) p.add(k);
        return p;
    }

    /** Construtor de formulários: rótulo acima do campo, em uma ou duas colunas. */
    public static final class Form {
        private int larguraMin = 0;
        private final JPanel painel = new JPanel(new GridBagLayout()) {
            @Override public Dimension getPreferredSize() {
                var d = super.getPreferredSize();
                return new Dimension(Math.max(larguraMin, d.width), d.height);
            }
        };
        private int linha = 0;

        public Form() { painel.setOpaque(false); }

        private static JLabel rotulo(String texto) {
            var l = new JLabel(texto);
            l.setForeground(Tema.SUAVE);
            l.setFont(l.getFont().deriveFont(Math.max(11f, Tema.fonte() - 1f)));
            return l;
        }

        private void add(Component c, int x, int y, int largura, Insets in) {
            var g = new GridBagConstraints();
            g.gridx = x; g.gridy = y; g.gridwidth = largura; g.weightx = 1;
            g.fill = GridBagConstraints.HORIZONTAL;
            g.anchor = GridBagConstraints.WEST;
            g.insets = in;
            if (c instanceof JComboBox<?>) g.ipady = 8;
            painel.add(c, g);
        }

        public Form campo(String rotulo, JComponent c) {
            add(rotulo(rotulo), 0, linha * 2, 2, new Insets(linha == 0 ? 0 : 12, 0, 3, 0));
            add(c, 0, linha * 2 + 1, 2, new Insets(0, 0, 0, 0));
            linha++;
            return this;
        }

        public Form campos(String r1, JComponent c1, String r2, JComponent c2) {
            int top = linha == 0 ? 0 : 12;
            add(rotulo(r1), 0, linha * 2, 1, new Insets(top, 0, 3, 6));
            add(rotulo(r2), 1, linha * 2, 1, new Insets(top, 6, 3, 0));
            add(c1, 0, linha * 2 + 1, 1, new Insets(0, 0, 0, 6));
            add(c2, 1, linha * 2 + 1, 1, new Insets(0, 6, 0, 0));
            linha++;
            return this;
        }

        public Form extra(JComponent c) {
            add(c, 0, linha * 2, 2, new Insets(12, 0, 0, 0));
            linha++;
            return this;
        }

        public JPanel pronto(int larguraMinima) {
            larguraMin = larguraMinima;
            var topo = new JPanel(new BorderLayout());
            topo.setOpaque(false);
            topo.add(painel, BorderLayout.NORTH);
            return topo;
        }
    }

    /** Gráfico simples de barras (valores em centavos). */
    public static final class GraficoBarras extends JComponent {
        private long[] valores = new long[0];
        private String[] rotulos = new String[0];

        public GraficoBarras() { setPreferredSize(new Dimension(300, 170)); }

        public void definir(long[] v, String[] r) {
            valores = v;
            rotulos = r;
            repaint();
        }

        @Override protected void paintComponent(Graphics gg) {
            var g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int n = valores.length;
            if (n == 0) { g.dispose(); return; }
            long max = 1;
            for (long v : valores) max = Math.max(max, v);
            var fonte = getFont().deriveFont(Math.max(10f, Tema.fonte() - 3f));
            g.setFont(fonte);
            var fm = g.getFontMetrics();
            int baixo = fm.getHeight() + 6, topo = fm.getHeight() + 6;
            int areaH = getHeight() - baixo - topo, w = getWidth();
            int passo = w / n, larg = Math.min(34, passo - 10);
            g.setColor(Tema.BORDA);
            g.drawLine(0, topo + areaH, w, topo + areaH);
            for (int i = 0; i < n; i++) {
                int h = (int) Math.round(areaH * (valores[i] / (double) max));
                if (valores[i] > 0) h = Math.max(h, 4);
                int x = i * passo + (passo - larg) / 2, y = topo + areaH - h;
                boolean hoje = i == n - 1;
                g.setColor(hoje ? Tema.ROSA : Tema.alfa(Tema.ROSA, 110));
                if (valores[i] > 0) g.fillRoundRect(x, y, larg, h, 8, 8);
                g.setColor(Tema.SUAVE);
                String r = rotulos[i];
                g.drawString(r, i * passo + (passo - fm.stringWidth(r)) / 2, getHeight() - 4);
                if (valores[i] > 0) {
                    String v = Formatos.moeda(valores[i]).replace("R$ ", "");
                    g.setColor(Tema.TEXTO);
                    g.drawString(v, Math.max(0, Math.min(w - fm.stringWidth(v), i * passo + (passo - fm.stringWidth(v)) / 2)), y - 4);
                }
            }
            g.dispose();
        }
    }
}
