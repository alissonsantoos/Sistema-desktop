package br.com.beautifulstudio.view;

import br.com.beautifulstudio.controller.CadastroController;
import br.com.beautifulstudio.controller.StudioController;
import br.com.beautifulstudio.model.Cadastro;
import br.com.beautifulstudio.service.DashboardService;
import br.com.beautifulstudio.service.OperacaoService;
import br.com.beautifulstudio.service.UsuarioService;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Janela principal: login, menu lateral com usuário e área de conteúdo. */
public class StudioView extends JFrame implements ConfiguracoesPanel.Shell {

    private final StudioController c;
    private final Map<String, Supplier<JComponent>> paginas = new LinkedHashMap<>();
    private final Map<String, JButton> botoes = new java.util.HashMap<>();
    private final JPanel area = new JPanel(new BorderLayout());
    private String atual;
    private String secaoConfig = "Minha conta";
    private CadastroController cc;
    private OperacaoService op;

    public StudioView(StudioController c) throws Exception {
        super("Beautiful Studio");
        this.c = c;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 640));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        login();
    }

    private void mostrar(JComponent p) {
        setContentPane(p);
        revalidate();
        repaint();
    }

    private void login() throws Exception {
        getRootPane().setDefaultButton(null);
        boolean primeiro = c.primeiro();
        var painel = new LoginPanel(c, primeiro, () -> { try { inicio(); } catch (Exception x) { Dialogos.erro(this, x); } }, () -> { try { login(); } catch (Exception x) { Dialogos.erro(this, x); } });
        mostrar(painel);
        getRootPane().setDefaultButton((JButton) painel.getClientProperty("botaoPadrao"));
    }

    // ---------------- estrutura principal ----------------
    private void inicio() throws Exception {
        getRootPane().setDefaultButton(null);
        paginas.clear();
        botoes.clear();
        atual = null;
        var user = c.service().usuarioAtual();
        cc = new CadastroController(c.cadastros());
        op = new OperacaoService(c.service());
        var shell = new JPanel(new BorderLayout());
        var nav = new JPanel();
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBackground(Tema.SUPERFICIE);
        nav.setBorder(BorderFactory.createEmptyBorder(20, 14, 12, 14));

        var marca = new JLabel(c.identidade().nome(), Icones.de("loja", 28), SwingConstants.LEFT);
        var id = c.identidade();
        if (id.logo() != null) marca.setIcon(new ImageIcon(new ImageIcon(id.logo()).getImage().getScaledInstance(-1, 36, Image.SCALE_SMOOTH)));
        marca.setIconTextGap(10);
        marca.setForeground(Tema.ROSA);
        marca.setFont(marca.getFont().deriveFont(Font.BOLD, 17f));
        marca.setAlignmentX(Component.LEFT_ALIGNMENT);
        marca.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
        nav.add(marca);
        nav.add(Box.createVerticalStrut(22));

        var ctl = cc;
        if (c.service().permite("Configurações", true)) {
            registrar(nav, "Painel", "painel", () -> {
                try { return new DashboardPanel(new DashboardService(c.service()), user.exibicao(), this::abrirNovo); }
                catch (Exception x) { throw new IllegalStateException(x); }
            });
        }
        if (c.service().permite("Agenda", false)) registrar(nav, "Agenda", "calendario", () -> new AgendaPanel(op));
        for (var t : Cadastro.Tipo.values()) {
            if (c.service().permite(t.titulo, false)) registrar(nav, t.titulo, switch (t) { case CLIENTES -> "pessoas"; case PROFISSIONAIS -> "pessoa"; case SERVICOS -> "tesoura"; }, () -> new CadastroPanel(ctl, op, t));
        }
        if (c.service().permite("Financeiro", false)) registrar(nav, "Financeiro", "dinheiro", () -> new FinanceiroPanel(op));
        if (c.service().permite("Comissões", false)) registrar(nav, "Comissões", "percentual", () -> new ComissoesPanel(op));

        var rodape = new JPanel();
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));
        rodape.setBackground(Tema.SUPERFICIE);
        rodape.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.BORDA), BorderFactory.createEmptyBorder(10, 14, 12, 14)));
        registrar(rodape, "Configurações", "engrenagem", () -> new ConfiguracoesPanel(c, cc, op, new UsuarioService(c.service()), this, secaoConfig));
        rodape.add(Box.createVerticalStrut(8));
        rodape.add(usuario(user));
        nav.add(Box.createVerticalGlue());

        var scroll = new JScrollPane(nav);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Tema.SUPERFICIE);
        var lateral = new JPanel(new BorderLayout());
        lateral.setPreferredSize(new Dimension(250, 0));
        lateral.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Tema.BORDA));
        lateral.add(scroll);
        lateral.add(rodape, BorderLayout.SOUTH);
        shell.add(lateral, BorderLayout.WEST);
        area.setBackground(Tema.FUNDO);
        shell.add(area);
        mostrar(shell);
        atalhosDeMenu(shell);
        String inicial = paginas.containsKey("Painel") ? "Painel" : paginas.containsKey("Agenda") ? "Agenda" : paginas.keySet().iterator().next();
        abrir(inicial);
    }

    private JPanel usuario(br.com.beautifulstudio.model.Usuario u) {
        var p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        var av = new Ui.Avatar(u.exibicao(), 36);
        var w = new JPanel(new BorderLayout());
        w.setOpaque(false);
        w.add(av, BorderLayout.CENTER);
        p.add(w, BorderLayout.WEST);
        var t = new JPanel(new GridLayout(2, 1));
        t.setOpaque(false);
        var n = new JLabel(u.exibicao());
        n.setFont(n.getFont().deriveFont(Font.BOLD));
        n.setToolTipText(u.email());
        var r = Ui.suave(Formatos.texto(u.perfil()));
        r.setFont(r.getFont().deriveFont(Math.max(11f, Tema.fonte() - 2f)));
        t.add(n);
        t.add(r);
        p.add(t);
        var acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acoes.setOpaque(false);
        var tema = Ui.iconeBotao(Tema.escuro ? "sol" : "lua", Tema.escuro ? "Mudar para o tema claro" : "Mudar para o tema escuro");
        tema.addActionListener(e -> { Tema.alternar(); recarregar(atual.equals("Configurações") ? secaoConfig : null); });
        var sair = Ui.iconeBotao("sair", "Sair");
        sair.addActionListener(e -> {
            if (Tema.confirmar(this, "Encerrar a sessão?", "Sair")) sair();
        });
        acoes.add(tema);
        acoes.add(sair);
        p.add(acoes, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        return p;
    }

    private void registrar(JPanel p, String nome, String icone, Supplier<JComponent> pagina) {
        paginas.put(nome, pagina);
        var b = new JButton(nome, Icones.de(icone, 20));
        b.setIconTextGap(12);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.putClientProperty("FlatLaf.style", "arc:18;borderWidth:0;margin:8,14,8,14");
        b.getAccessibleContext().setAccessibleName(nome);
        botoes.put(nome, b);
        b.addActionListener(e -> abrir(nome));
        p.add(b);
        p.add(Box.createVerticalStrut(4));
    }

    private void atalhosDeMenu(JComponent raiz) {
        int i = 1;
        for (String nome : paginas.keySet()) {
            if (nome.equals("Configurações") || i > 9) continue;
            String n = nome;
            Tema.atalho(raiz, "ctrl " + i, () -> abrir(n));
            i++;
        }
    }

    private void destacar() {
        botoes.forEach((n, b) -> {
            boolean sel = n.equals(atual);
            if (sel) Tema.principal(b);
            else {
                b.putClientProperty("FlatLaf.style", "arc:18;borderWidth:0;margin:8,14,8,14;background:" + String.format("#%06X", Tema.SUPERFICIE.getRGB() & 0xFFFFFF) + ";hoverBackground:" + String.format("#%06X", Tema.ROSA_SUAVE.getRGB() & 0xFFFFFF));
                b.setFont(b.getFont().deriveFont(Font.PLAIN));
                b.setForeground(Tema.TEXTO);
            }
        });
    }

    private void abrir(String nome) {
        var fabrica = paginas.get(nome);
        if (fabrica == null) return;
        atual = nome;
        destacar();
        try {
            var corpo = fabrica.get();
            area.removeAll();
            area.add(corpo);
            area.revalidate();
            area.repaint();
        } catch (Exception x) {
            Dialogos.erro(this, x instanceof IllegalStateException && x.getCause() instanceof Exception e ? e : x);
        }
    }

    /** Abre o módulo e já inicia a criação de um registro. */
    private void abrirNovo(String nome) {
        abrir(nome);
        if (area.getComponentCount() > 0 && area.getComponent(0) instanceof Criavel k) SwingUtilities.invokeLater(k::novo);
    }

    // ---------------- ConfiguracoesPanel.Shell ----------------
    @Override public void recarregar(String secao) {
        try {
            if (secao != null) secaoConfig = secao;
            String voltar = atual;
            inicio();
            abrir(secao != null ? "Configurações" : voltar);
        } catch (Exception x) {
            Dialogos.erro(this, x);
        }
    }

    @Override public void sair() {
        c.sair();
        paginas.clear();
        botoes.clear();
        secaoConfig = "Minha conta";
        try { login(); } catch (Exception x) { Dialogos.erro(this, x); }
    }
}
