package br.com.beautifulstudio.view;

import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.*;

/** Diálogos de formulário com validação embutida, avisos rápidos e tratamento padrão de erros. */
public final class Dialogos {

    private Dialogos() {}

    @FunctionalInterface public interface Acao { void executar() throws Exception; }

    public static String mensagem(Exception e) {
        Throwable t = e instanceof java.util.concurrent.ExecutionException && e.getCause() != null ? e.getCause() : e;
        if (t instanceof IllegalArgumentException || t instanceof SecurityException) return t.getMessage();
        if (t instanceof java.sql.SQLException s && String.valueOf(s.getMessage()).contains("UNIQUE")) return "Já existe um registro com estes dados (CPF ou e-mail duplicado).";
        t.printStackTrace();
        return "Não foi possível concluir a operação.";
    }

    public static void erro(Component pai, Exception e) {
        JOptionPane.showMessageDialog(pai, mensagem(e), "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    private static Component primeiroCampo(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof JTextComponent t && t.isEditable() && t.isEnabled()) return x;
            if (x instanceof JComboBox<?> || x instanceof JRadioButton) return x;
            if (x instanceof Container k) { var r = primeiroCampo(k); if (r != null) return r; }
        }
        return null;
    }

    /**
     * Abre um formulário modal. O botão principal executa {@code salvar} fora da thread de tela;
     * se falhar, a mensagem aparece no próprio formulário e ele continua aberto.
     * @return true se salvou
     */
    public static boolean formulario(Component pai, String titulo, String subtitulo, JComponent corpo, String acaoOk, Acao salvar) {
        Window dono = pai instanceof Window w ? w : SwingUtilities.getWindowAncestor(pai);
        var d = new JDialog(dono, titulo, Dialog.ModalityType.APPLICATION_MODAL);
        boolean[] ok = {false};
        var raiz = new JPanel(new BorderLayout(0, 14));
        raiz.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        var cab = new JPanel(new GridLayout(0, 1, 0, 2));
        cab.setOpaque(false);
        var t = new JLabel(titulo);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 19f));
        cab.add(t);
        if (subtitulo != null) cab.add(Ui.suave(subtitulo));
        raiz.add(cab, BorderLayout.NORTH);
        raiz.add(corpo);

        var erro = new JLabel(" ");
        erro.setForeground(Tema.PERIGO);
        var cancelar = Ui.botao("Cancelar", null);
        var salvarBtn = Ui.primario(acaoOk, null);
        var botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelar);
        botoes.add(salvarBtn);
        var sul = new JPanel(new BorderLayout(0, 10));
        sul.setOpaque(false);
        sul.add(erro, BorderLayout.NORTH);
        sul.add(botoes);
        raiz.add(sul, BorderLayout.SOUTH);

        cancelar.addActionListener(e -> d.dispose());
        salvarBtn.addActionListener(e -> {
            erro.setText(" ");
            salvarBtn.setEnabled(false);
            salvarBtn.setText("Aguarde...");
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() throws Exception { salvar.executar(); return null; }
                @Override protected void done() {
                    try {
                        get();
                        ok[0] = true;
                        d.dispose();
                    } catch (Exception x) {
                        erro.setText("<html><body style='width:380px'>" + mensagem(x).replace("<", "&lt;") + "</body></html>");
                        salvarBtn.setEnabled(true);
                        salvarBtn.setText(acaoOk);
                        d.pack();
                    }
                }
            }.execute();
        });
        d.setContentPane(raiz);
        d.getRootPane().setDefaultButton(salvarBtn);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setMinimumSize(d.getSize());
        d.setLocationRelativeTo(dono);
        SwingUtilities.invokeLater(() -> { var f = primeiroCampo(corpo); if (f != null) f.requestFocusInWindow(); });
        d.setVisible(true);
        return ok[0];
    }

    /** Diálogo informativo com um botão "Fechar" (conteúdo livre). */
    public static void informacao(Component pai, String titulo, JComponent corpo) {
        Window dono = pai instanceof Window w ? w : SwingUtilities.getWindowAncestor(pai);
        var d = new JDialog(dono, titulo, Dialog.ModalityType.APPLICATION_MODAL);
        var raiz = new JPanel(new BorderLayout(0, 14));
        raiz.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        var t = new JLabel(titulo);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 19f));
        raiz.add(t, BorderLayout.NORTH);
        raiz.add(corpo);
        var fechar = Ui.primario("Fechar", null);
        fechar.addActionListener(e -> d.dispose());
        var b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        b.setOpaque(false);
        b.add(fechar);
        raiz.add(b, BorderLayout.SOUTH);
        d.setContentPane(raiz);
        d.getRootPane().setDefaultButton(fechar);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setLocationRelativeTo(dono);
        d.setVisible(true);
    }

    /** Aviso rápido não bloqueante, no rodapé da janela. */
    public static void aviso(Component origem, String texto) {
        var raiz = SwingUtilities.getRootPane(origem);
        if (raiz == null) return;
        var camada = raiz.getLayeredPane();
        var l = new JLabel(texto, Icones.de("check", 18), SwingConstants.LEFT) {
            @Override protected void paintComponent(Graphics gg) {
                var g = (Graphics2D) gg.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Color.decode("#2B2530"));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g.dispose();
                super.paintComponent(gg);
            }
        };
        l.setForeground(Color.WHITE);
        l.setIconTextGap(10);
        l.setOpaque(false);
        l.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 20));
        var tam = l.getPreferredSize();
        l.setBounds((camada.getWidth() - tam.width) / 2, camada.getHeight() - tam.height - 28, tam.width, tam.height);
        camada.add(l, JLayeredPane.POPUP_LAYER);
        camada.repaint();
        var t = new Timer(2600, e -> { camada.remove(l); camada.repaint(); });
        t.setRepeats(false);
        t.start();
    }
}
