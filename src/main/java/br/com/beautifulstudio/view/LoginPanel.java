package br.com.beautifulstudio.view;

import br.com.beautifulstudio.controller.StudioController;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.prefs.Preferences;

/** Tela de entrada (ou criação do primeiro administrador). */
public class LoginPanel extends JPanel {

    public LoginPanel(StudioController c, boolean primeiro, Runnable aoEntrar, Runnable aoCriar) throws Exception {
        super(new GridBagLayout());
        var prefs = Preferences.userNodeForPackage(LoginPanel.class);
        var card = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics gg) {
                var g2 = (Graphics2D) gg.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(55, 15, 35, 35));
                g2.fillRoundRect(8, 10, getWidth() - 16, getHeight() - 12, 38, 38);
                g2.setColor(Tema.SUPERFICIE);
                g2.fillRoundRect(0, 0, getWidth() - 12, getHeight() - 14, 34, 34);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 12));

        var id = c.identidade();
        var marca = new JLabel(id.nome());
        marca.setIcon(id.logo() != null ? logo(id.logo(), 64) : Icones.de("loja", 48));
        marca.setForeground(Tema.ROSA);
        marca.setFont(marca.getFont().deriveFont(Font.BOLD, 22f));
        marca.setHorizontalAlignment(SwingConstants.CENTER);
        marca.setHorizontalTextPosition(SwingConstants.CENTER);
        marca.setVerticalTextPosition(SwingConstants.BOTTOM);
        marca.setIconTextGap(10);

        var titulo = new JLabel(primeiro ? "Crie sua conta" : "Bem-vindo de volta", SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 24f));
        var sub = new JLabel(primeiro ? "Configure o administrador do salão." : "Entre para gerenciar seu estabelecimento.", SwingConstants.CENTER);
        sub.setForeground(Tema.SUAVE);

        var email = new JTextField(prefs.get("ultimoEmail", ""));
        var senha = new JPasswordField();
        var confirma = new JPasswordField();
        Campos.limite(email, 100);
        Campos.limite(senha, 35);
        Campos.limite(confirma, 35);
        email.putClientProperty("JTextField.placeholderText", "seu@email.com");
        senha.putClientProperty("JTextField.placeholderText", primeiro ? "8 a 35 caracteres" : "Digite sua senha");
        confirma.putClientProperty("JTextField.placeholderText", "Repita a senha");
        email.putClientProperty("JTextField.leadingIcon", Icones.de("email", 16));
        senha.putClientProperty("JTextField.leadingIcon", Icones.de("cadeado", 16));
        confirma.putClientProperty("JTextField.leadingIcon", Icones.de("cadeado", 16));
        senha.putClientProperty("JPasswordField.showRevealButton", true);
        confirma.putClientProperty("JPasswordField.showRevealButton", true);

        var msg = new JLabel(" ");
        msg.setForeground(Tema.PERIGO);
        var b = Ui.primario(primeiro ? "Criar administrador" : "Entrar", primeiro ? "check" : "sair");

        var form = new Ui.Form().campo("E-mail", email).campo("Senha", senha);
        if (primeiro) form.campo("Confirmar senha", confirma);
        form.extra(msg).extra(b);
        var centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.setBorder(BorderFactory.createEmptyBorder(30, 44, 30, 44));
        var g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(0, 0, 4, 0);
        centro.add(marca, g);
        g.gridy = 1; g.insets = new Insets(14, 0, 2, 0); centro.add(titulo, g);
        g.gridy = 2; g.insets = new Insets(0, 0, 18, 0); centro.add(sub, g);
        g.gridy = 3; g.insets = new Insets(0, 0, 0, 0); centro.add(form.pronto(330), g);
        var versao = new JLabel("v" + ConfiguracoesPanel.VERSAO, SwingConstants.CENTER);
        versao.setForeground(Tema.SUAVE);
        versao.setFont(versao.getFont().deriveFont(11f));
        g.gridy = 4; g.insets = new Insets(14, 0, 0, 0); centro.add(versao, g);
        card.add(centro);
        add(card);

        b.addActionListener(ev -> {
            String e = email.getText().trim();
            char[] pass = senha.getPassword();
            char[] conf = confirma.getPassword();
            if (e.isBlank() || pass.length == 0) { Arrays.fill(pass, '\0'); Arrays.fill(conf, '\0'); msg.setText("Preencha o e-mail e a senha."); return; }
            if (primeiro && !Arrays.equals(pass, conf)) { Arrays.fill(pass, '\0'); Arrays.fill(conf, '\0'); msg.setText("As senhas não coincidem."); return; }
            msg.setText(" ");
            for (var x : new JComponent[]{b, email, senha, confirma}) x.setEnabled(false);
            b.setText("Aguarde...");
            new SwingWorker<Boolean, Void>() {
                @Override protected Boolean doInBackground() throws Exception {
                    if (primeiro) { c.criar(e, pass); return true; }
                    return c.entrar(e, pass);
                }
                @Override protected void done() {
                    try {
                        if (!get()) { msg.setText("E-mail ou senha incorretos."); return; }
                        prefs.put("ultimoEmail", e);
                        if (primeiro) aoCriar.run(); else aoEntrar.run();
                    } catch (Exception x) {
                        msg.setText(Dialogos.mensagem(x));
                    } finally {
                        Arrays.fill(conf, '\0');
                        for (var y : new JComponent[]{b, email, senha, confirma}) y.setEnabled(true);
                        b.setText(primeiro ? "Criar administrador" : "Entrar");
                        senha.setText("");
                        confirma.setText("");
                    }
                }
            }.execute();
        });
        SwingUtilities.invokeLater(() -> (email.getText().isBlank() ? email : senha).requestFocusInWindow());
        putClientProperty("botaoPadrao", b);
    }

    private static ImageIcon logo(byte[] data, int max) {
        var i = new ImageIcon(data);
        double k = Math.min((double) max / i.getIconWidth(), (double) max / i.getIconHeight());
        return new ImageIcon(i.getImage().getScaledInstance(Math.max(1, (int) (i.getIconWidth() * k)), Math.max(1, (int) (i.getIconHeight() * k)), Image.SCALE_SMOOTH));
    }

    @Override protected void paintComponent(Graphics gg) {
        super.paintComponent(gg);
        var g2 = (Graphics2D) gg.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, Color.decode("#71354F"), getWidth(), getHeight(), Color.decode("#C47D98")));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(new Color(255, 255, 255, 24));
        g2.fillOval(-150, -170, 450, 450);
        g2.fillOval(getWidth() - 250, getHeight() - 230, 440, 440);
        g2.dispose();
    }
}
