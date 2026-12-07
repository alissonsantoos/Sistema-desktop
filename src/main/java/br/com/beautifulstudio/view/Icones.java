package br.com.beautifulstudio.view;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.util.Locale;

/** Ícones de traço desenhados em grade 24x24, na cor do componente. */
public final class Icones {

    private Icones() {}

    public static Icon de(String nome, int size) {
        String n = nome.toLowerCase(Locale.ROOT);
        return new Icon() {
            public int getIconWidth() { return size; }
            public int getIconHeight() { return size; }
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.scale(size / 24.0, size / 24.0);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                Color cor = c == null ? Color.GRAY : c.getForeground();
                if (c != null && !c.isEnabled()) cor = new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 110);
                g.setColor(cor);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                desenhar(g, n);
                g.dispose();
            }
        };
    }

    private static void linhas(Graphics2D g, int... p) {
        for (int i = 0; i + 3 < p.length; i += 4) g.drawLine(p[i], p[i + 1], p[i + 2], p[i + 3]);
    }

    private static void pessoa(Graphics2D g, int dx, int s) {
        g.drawOval(dx + 8 - s / 2 + 0, 3, 8, 8);
        g.draw(new Arc2D.Double(dx + 4, 14, 16, 14, 0, 180, Arc2D.OPEN));
    }

    private static void desenhar(Graphics2D g, String n) {
        switch (n) {
            case "painel" -> { for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) g.drawRoundRect(3 + i * 10, 3 + j * 10, 8, 8, 2, 2); }
            case "calendario" -> { g.drawRoundRect(3, 5, 18, 16, 3, 3); linhas(g, 3, 10, 21, 10, 8, 3, 8, 7, 16, 3, 16, 7); }
            case "pessoa" -> pessoa(g, 0, 8);
            case "pessoas" -> { g.drawOval(5, 4, 7, 7); g.draw(new Arc2D.Double(2, 14, 13, 12, 0, 180, Arc2D.OPEN)); g.draw(new Arc2D.Double(13, 5, 6, 6, 270, 180, Arc2D.OPEN)); g.draw(new Arc2D.Double(15, 14, 7, 10, 0, 100, Arc2D.OPEN)); }
            case "tesoura" -> { g.drawOval(3, 3, 6, 6); g.drawOval(3, 15, 6, 6); linhas(g, 8, 8, 21, 21, 8, 16, 21, 3); }
            case "dinheiro" -> { g.drawRoundRect(2, 5, 20, 14, 3, 3); g.drawOval(9, 8, 6, 8); linhas(g, 5, 9, 5, 9, 19, 15, 19, 15); }
            case "percentual" -> { g.drawOval(4, 4, 5, 5); g.drawOval(15, 15, 5, 5); linhas(g, 19, 5, 5, 19); }
            case "engrenagem" -> { g.drawOval(5, 5, 14, 14); g.drawOval(9, 9, 6, 6); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; g.drawLine((int) Math.round(12 + 7 * Math.cos(a)), (int) Math.round(12 + 7 * Math.sin(a)), (int) Math.round(12 + 10.5 * Math.cos(a)), (int) Math.round(12 + 10.5 * Math.sin(a))); } }
            case "sair" -> { g.drawPolyline(new int[]{10, 4, 4, 10}, new int[]{3, 3, 21, 21}, 4); linhas(g, 9, 12, 21, 12, 16, 7, 21, 12, 16, 17, 21, 12); }
            case "sol" -> { g.drawOval(7, 7, 10, 10); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; g.drawLine((int) Math.round(12 + 8 * Math.cos(a)), (int) Math.round(12 + 8 * Math.sin(a)), (int) Math.round(12 + 11 * Math.cos(a)), (int) Math.round(12 + 11 * Math.sin(a))); } }
            case "lua" -> { g.draw(new Arc2D.Double(3, 3, 18, 18, 60, 270, Arc2D.OPEN)); g.draw(new Arc2D.Double(9, 2, 15, 15, 200, 130, Arc2D.OPEN)); }
            case "buscar" -> { g.drawOval(3, 3, 12, 12); linhas(g, 14, 14, 21, 21); }
            case "mais" -> linhas(g, 12, 4, 12, 20, 4, 12, 20, 12);
            case "editar" -> { g.drawPolyline(new int[]{4, 8, 20, 16, 4}, new int[]{20, 19, 7, 3, 16}, 5); linhas(g, 4, 20, 4, 16, 14, 6, 18, 10); }
            case "lixeira" -> { linhas(g, 3, 6, 21, 6, 9, 3, 15, 3, 10, 10, 10, 17, 14, 10, 14, 17); g.drawRoundRect(6, 6, 12, 15, 2, 2); }
            case "restaurar" -> { g.draw(new Arc2D.Double(4, 4, 16, 16, 40, 280, Arc2D.OPEN)); linhas(g, 6, 3, 6, 8, 6, 8, 11, 8); }
            case "baixar" -> { linhas(g, 12, 4, 12, 15, 7, 11, 12, 15, 17, 11, 12, 15, 4, 20, 20, 20); }
            case "subir" -> { linhas(g, 12, 15, 12, 4, 7, 8, 12, 4, 17, 8, 12, 4, 4, 20, 20, 20); }
            case "imagem" -> { g.drawRoundRect(3, 4, 18, 16, 2, 2); g.drawOval(6, 7, 4, 4); g.drawPolyline(new int[]{4, 11, 15, 20}, new int[]{18, 12, 16, 10}, 4); }
            case "ajuda" -> { g.drawOval(3, 3, 18, 18); g.draw(new Arc2D.Double(8.5, 7, 7, 6, 160, -200, Arc2D.OPEN)); linhas(g, 12, 13, 12, 14); g.fillOval(11, 16, 2, 2); }
            case "info" -> { g.drawOval(3, 3, 18, 18); linhas(g, 12, 10, 12, 17); g.fillOval(11, 6, 2, 2); }
            case "imprimir" -> { g.drawRect(6, 3, 12, 5); g.drawRoundRect(3, 8, 18, 9, 2, 2); g.drawRect(7, 14, 10, 7); }
            case "cadeado" -> { g.drawRoundRect(5, 10, 14, 11, 3, 3); g.draw(new Arc2D.Double(8, 3, 8, 14, 0, 180, Arc2D.OPEN)); linhas(g, 12, 14, 12, 17); }
            case "email" -> { g.drawRoundRect(3, 5, 18, 14, 3, 3); linhas(g, 3, 6, 12, 13, 12, 13, 21, 6); }
            case "pasta" -> { g.drawPolyline(new int[]{3, 3, 10, 12, 21, 21, 3}, new int[]{19, 5, 5, 8, 8, 19, 19}, 7); }
            case "relogio" -> { g.drawOval(3, 3, 18, 18); linhas(g, 12, 7, 12, 12, 12, 12, 16, 14); }
            case "historico" -> { g.draw(new Arc2D.Double(4, 4, 16, 16, 60, 300, Arc2D.OPEN)); linhas(g, 12, 8, 12, 12, 12, 12, 15, 14, 4, 4, 4, 9, 4, 9, 9, 9); }
            case "check" -> g.drawPolyline(new int[]{4, 10, 20}, new int[]{12, 18, 6}, 3);
            case "alerta" -> { g.drawPolyline(new int[]{12, 22, 2, 12}, new int[]{3, 20, 20, 3}, 4); linhas(g, 12, 9, 12, 14); g.fillOval(11, 16, 2, 2); }
            case "presente" -> { g.drawRect(4, 10, 16, 11); g.drawRect(3, 7, 18, 3); linhas(g, 12, 7, 12, 21); g.draw(new Arc2D.Double(7, 2, 5, 5, 270, 270, Arc2D.OPEN)); g.draw(new Arc2D.Double(12, 2, 5, 5, 0, 270, Arc2D.OPEN)); }
            case "loja" -> { g.drawRect(4, 10, 16, 11); g.drawPolyline(new int[]{2, 5, 19, 22}, new int[]{10, 3, 3, 10}, 4); g.drawRect(10, 14, 5, 7); }
            case "paleta" -> { g.drawOval(3, 3, 18, 18); g.drawOval(7, 9, 3, 3); g.drawOval(13, 7, 3, 3); g.drawOval(15, 13, 3, 3); }
            case "voltar" -> { linhas(g, 4, 12, 20, 12, 4, 12, 11, 5, 4, 12, 11, 19); }
            case "direita" -> linhas(g, 9, 5, 16, 12, 16, 12, 9, 19);
            case "esquerda" -> linhas(g, 15, 5, 8, 12, 8, 12, 15, 19);
            case "filtro" -> g.drawPolyline(new int[]{3, 21, 14, 14, 10, 10, 3}, new int[]{4, 4, 12, 20, 18, 12, 4}, 7);
            case "x" -> linhas(g, 5, 5, 19, 19, 19, 5, 5, 19);
            default -> g.draw(new Arc2D.Double(4, 4, 16, 16, 30, 300, Arc2D.OPEN));
        }
    }
}
