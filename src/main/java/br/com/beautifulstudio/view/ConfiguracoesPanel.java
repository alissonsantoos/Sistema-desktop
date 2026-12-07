package br.com.beautifulstudio.view;

import br.com.beautifulstudio.controller.CadastroController;
import br.com.beautifulstudio.controller.StudioController;
import br.com.beautifulstudio.config.Database;
import br.com.beautifulstudio.model.Cadastro;
import br.com.beautifulstudio.service.OperacaoService;
import br.com.beautifulstudio.service.UsuarioService;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/** Configurações organizadas em seções, sem páginas vazias: conta, estabelecimento, usuários, aparência, dados, lixeira e ajuda. */
public class ConfiguracoesPanel extends JPanel {

    public static final String VERSAO = "2.2";

    /** O que a tela de configurações precisa pedir à janela principal. */
    public interface Shell {
        void recarregar(String secao);
        void sair();
    }

    private record Secao(String nome, String icone, String descricao, Supplier<JComponent> conteudo) {}

    private final StudioController c;
    private final CadastroController cc;
    private final OperacaoService op;
    private final UsuarioService users;
    private final Shell shell;
    private final boolean admin;
    private final JPanel area = new JPanel(new BorderLayout());
    private final List<Secao> secoes = new ArrayList<>();
    private final List<JButton> botoes = new ArrayList<>();
    private byte[] logo;

    public ConfiguracoesPanel(StudioController c, CadastroController cc, OperacaoService op, UsuarioService users, Shell shell, String inicial) {
        super(new BorderLayout(20, 16));
        this.c = c; this.cc = cc; this.op = op; this.users = users; this.shell = shell;
        admin = c.service().permite("Configurações", true);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        secoes.add(new Secao("Minha conta", "pessoa", "Nome, acesso e senha", this::conta));
        if (admin) {
            secoes.add(new Secao("Estabelecimento", "loja", "Nome e logomarca", this::estabelecimento));
            secoes.add(new Secao("Usuários", "pessoas", "Contas e permissões", () -> new UsuariosPanel(users)));
        }
        secoes.add(new Secao("Aparência", "paleta", "Tema e tamanho do texto", this::aparencia));
        if (admin) secoes.add(new Secao("Backup", "baixar", "Cópia e restauração dos dados", this::backup));
        if (Arrays.stream(Cadastro.Tipo.values()).anyMatch(t -> cc.service().podeEditar(t))) secoes.add(new Secao("Lixeira", "lixeira", "Restaurar registros excluídos", this::lixeira));
        secoes.add(new Secao("Ajuda e sobre", "ajuda", "Atalhos, passo a passo e versão", this::ajuda));

        add(Ui.titulo("Configurações", "engrenagem"), BorderLayout.NORTH);
        var nav = new JPanel();
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setOpaque(false);
        for (var s : secoes) {
            var b = new JButton("<html><b>" + s.nome() + "</b><br><span style='font-size:90%'>" + s.descricao() + "</span></html>", Icones.de(s.icone(), 22));
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setIconTextGap(12);
            b.setAlignmentX(LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.putClientProperty("FlatLaf.style", "arc:18;borderWidth:0;margin:8,12,8,12");
            b.addActionListener(e -> abrir(s));
            botoes.add(b);
            nav.add(b);
            nav.add(Box.createVerticalStrut(4));
        }
        var navWrap = new JPanel(new BorderLayout());
        navWrap.setOpaque(false);
        navWrap.setPreferredSize(new Dimension(250, 0));
        navWrap.add(nav, BorderLayout.NORTH);
        add(navWrap, BorderLayout.WEST);
        area.setOpaque(false);
        add(area);
        abrir(secoes.stream().filter(s -> s.nome().equals(inicial)).findFirst().orElse(secoes.get(0)));
    }

    private void abrir(Secao s) {
        for (int i = 0; i < secoes.size(); i++) {
            boolean sel = secoes.get(i) == s;
            var b = botoes.get(i);
            b.putClientProperty("FlatLaf.style", "arc:18;borderWidth:0;margin:8,12,8,12;background:" + hex(sel ? Tema.ROSA_SUAVE : Tema.FUNDO) + ";hoverBackground:" + hex(Tema.ROSA_SUAVE));
            b.setForeground(sel ? Tema.ROSA : Tema.TEXTO);
        }
        area.removeAll();
        var conteudo = s.conteudo().get();
        var topo = new Rolavel();
        topo.add(conteudo, BorderLayout.NORTH);
        boolean rolavel = !(conteudo instanceof PainelTabela) && !(conteudo instanceof JTabbedPane);
        if (rolavel) {
            var sp = new JScrollPane(topo);
            sp.setBorder(null);
            sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            sp.getViewport().setOpaque(false);
            sp.setOpaque(false);
            sp.getVerticalScrollBar().setUnitIncrement(16);
            area.add(sp);
        } else {
            area.add(conteudo);
        }
        area.revalidate();
        area.repaint();
    }

    /** Painel que acompanha a largura da janela (sem rolagem horizontal). */
    private static final class Rolavel extends JPanel implements Scrollable {
        Rolavel() { super(new BorderLayout()); setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 96; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static String hex(Color c) { return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue()); }

    /** Texto que quebra linha conforme a largura disponível. */
    private static JTextArea texto(String t, boolean suave) {
        var a = new JTextArea(t);
        a.setEditable(false);
        a.setFocusable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setOpaque(false);
        a.setBorder(null);
        a.setColumns(1);
        a.setForeground(suave ? Tema.SUAVE : Tema.TEXTO);
        return a;
    }

    private JPanel cartao(String titulo, String sub, JComponent corpo) {
        var p = Tema.cartao(new BorderLayout(0, 14));
        p.setBorder(BorderFactory.createEmptyBorder(18, 20, 20, 20));
        var cab = new JPanel(new BorderLayout(0, 2));
        cab.setOpaque(false);
        cab.add(Ui.secao(titulo), BorderLayout.NORTH);
        if (sub != null) cab.add(texto(sub, true));
        p.add(cab, BorderLayout.NORTH);
        p.add(corpo);
        return p;
    }

    private static JPanel topo(JComponent c) {
        var w = new JPanel(new BorderLayout());
        w.setOpaque(false);
        w.add(c, BorderLayout.NORTH);
        return w;
    }

    /** Cartões lado a lado, com a mesma largura e altura própria. */
    private JPanel colunas(JComponent... cards) {
        var p = new JPanel(new GridLayout(1, cards.length, 16, 0));
        p.setOpaque(false);
        for (var c : cards) p.add(topo(c));
        return p;
    }

    /** Cartões um sobre o outro, na largura total. */
    private JPanel empilhar(JComponent... cards) {
        var p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        for (int i = 0; i < cards.length; i++) {
            if (i > 0) p.add(Box.createVerticalStrut(16));
            cards[i].setAlignmentX(LEFT_ALIGNMENT);
            p.add(cards[i]);
        }
        return p;
    }

    /** Lista vertical simples com espaço entre os itens. */
    private static JPanel pilha(JComponent... itens) {
        var p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        for (int i = 0; i < itens.length; i++) {
            if (i > 0) p.add(Box.createVerticalStrut(8));
            itens[i].setAlignmentX(LEFT_ALIGNMENT);
            p.add(itens[i]);
        }
        return p;
    }

    // ---------------- Minha conta ----------------
    private JComponent conta() {
        var u = c.service().usuarioAtual();
        var nome = new JTextField(u.nome());
        Campos.limite(nome, 80);
        nome.putClientProperty("JTextField.placeholderText", "Como você quer ser chamado(a)");
        var salvarNome = Ui.primario("Salvar nome", "check");
        salvarNome.addActionListener(e -> {
            try {
                c.service().alterarNome(nome.getText());
                shell.recarregar("Minha conta");
            } catch (Exception x) { Dialogos.erro(this, x); }
        });
        var topo = new JPanel(new BorderLayout(14, 0));
        topo.setOpaque(false);
        var av = new Ui.Avatar(u.exibicao(), 56);
        var avw = new JPanel(new BorderLayout());
        avw.setOpaque(false);
        avw.add(av, BorderLayout.NORTH);
        topo.add(avw, BorderLayout.WEST);
        var dados = new JPanel(new GridLayout(0, 1, 0, 4));
        dados.setOpaque(false);
        dados.add(new JLabel(u.email(), Icones.de("email", 16), SwingConstants.LEFT));
        var chipw = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        chipw.setOpaque(false);
        chipw.add(new Ui.Chip(Formatos.texto(u.perfil()), Tema.corRotulo(u.perfil())));
        dados.add(chipw);
        topo.add(dados);
        var form = new Ui.Form().extra(topo).campo("Nome de exibição", nome).extra(salvarNome);
        var cardConta = cartao("Dados da conta", "Seu nível de acesso é definido pelo administrador.", form.pronto(0));

        var atual = new JPasswordField();
        var nova = new JPasswordField();
        var conf = new JPasswordField();
        for (var f : new JPasswordField[]{atual, nova, conf}) Campos.limite(f, 35);
        var erro = new JLabel(" ");
        erro.setForeground(Tema.PERIGO);
        var mostrar = new JCheckBox("Mostrar senhas");
        mostrar.setOpaque(false);
        char eco = atual.getEchoChar();
        mostrar.addActionListener(e -> { for (var f : new JPasswordField[]{atual, nova, conf}) f.setEchoChar(mostrar.isSelected() ? (char) 0 : eco); });
        var salvar = Ui.primario("Alterar senha", "cadeado");
        salvar.addActionListener(e -> {
            char[] a = atual.getPassword(), n = nova.getPassword(), co = conf.getPassword();
            try {
                if (!Arrays.equals(n, co)) throw new IllegalArgumentException("As senhas não coincidem.");
                c.service().alterarSenha(a, n);
                erro.setText(" ");
                Dialogos.aviso(this, "Senha alterada.");
            } catch (Exception x) {
                erro.setText(Dialogos.mensagem(x));
            } finally {
                for (char[] arr : new char[][]{a, n, co}) Arrays.fill(arr, '\0');
                atual.setText(""); nova.setText(""); conf.setText("");
            }
        });
        var form2 = new Ui.Form().campo("Senha atual", atual).campo("Nova senha (8 a 35 caracteres)", nova).campo("Confirmar nova senha", conf).extra(mostrar).extra(erro).extra(salvar);
        var cardSenha = cartao("Alterar senha", "Use uma senha que só você conheça.", form2.pronto(0));
        return colunas(cardConta, cardSenha);
    }

    // ---------------- Estabelecimento ----------------
    private JComponent estabelecimento() {
        try {
            var id = c.identidade();
            logo = id.logo();
            var nome = new JTextField(id.nome());
            Campos.limite(nome, 80);
            var preview = new JLabel("", SwingConstants.CENTER);
            var nomePrev = new JLabel(id.nome(), SwingConstants.CENTER);
            nomePrev.setFont(nomePrev.getFont().deriveFont(Font.BOLD, 20f));
            nomePrev.setForeground(Tema.ROSA);
            Runnable atualizar = () -> {
                if (logo == null) { preview.setIcon(Icones.de("loja", 64)); preview.setForeground(Tema.alfa(Tema.SUAVE, 160)); preview.setText(""); }
                else preview.setIcon(new ImageIcon(new ImageIcon(logo).getImage().getScaledInstance(-1, 110, Image.SCALE_SMOOTH)));
                nomePrev.setText(nome.getText().isBlank() ? " " : nome.getText());
            };
            nome.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent e) { atualizar.run(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { atualizar.run(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { atualizar.run(); }
            });
            atualizar.run();
            var escolher = Ui.botao("Escolher logo", "imagem");
            escolher.addActionListener(e -> {
                var f = new JFileChooser();
                f.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PNG ou JPEG", "png", "jpg", "jpeg"));
                if (f.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                    try {
                        var p = f.getSelectedFile().toPath();
                        if (Files.size(p) > 5_000_000) throw new IllegalArgumentException("Imagem até 5 MB.");
                        logo = Files.readAllBytes(p);
                        atualizar.run();
                    } catch (Exception x) { Dialogos.erro(this, x); }
                }
            });
            var remover = Ui.botao("Remover", "lixeira");
            remover.addActionListener(e -> { logo = null; atualizar.run(); });
            var salvar = Ui.primario("Salvar alterações", "check");
            salvar.addActionListener(e -> {
                try {
                    c.salvar(nome.getText(), logo);
                    shell.recarregar("Estabelecimento");
                } catch (Exception x) { Dialogos.erro(this, x); }
            });
            var linhaBtn = new Ui.Linha(false);
            linhaBtn.add(escolher);
            linhaBtn.add(remover);
            var form = new Ui.Form().campo("Nome do salão", nome).extra(linhaBtn).extra(Ui.suave("PNG ou JPEG, até 5 MB e 4096 px.")).extra(salvar);
            var cardForm = cartao("Identidade", "Aparece no login e no menu lateral.", form.pronto(0));

            var pv = new JPanel(new GridLayout(0, 1, 0, 12));
            pv.setOpaque(false);
            pv.setBorder(BorderFactory.createEmptyBorder(30, 10, 30, 10));
            pv.add(preview);
            pv.add(nomePrev);
            var cardPrev = cartao("Pré-visualização", "Como a marca será exibida.", pv);
            return colunas(cardForm, cardPrev);
        } catch (Exception e) {
            return new JLabel("Não foi possível carregar a identidade.");
        }
    }

    // ---------------- Aparência ----------------
    private JComponent aparencia() {
        var temas = new JPanel(new GridLayout(1, 2, 12, 0));
        temas.setOpaque(false);
        temas.add(blocoTema("Claro", "sol", false));
        temas.add(blocoTema("Escuro", "lua", true));

        var grupo = new ButtonGroup();
        var tamanhos = new JPanel(new GridLayout(0, 1, 0, 6));
        tamanhos.setOpaque(false);
        int[] valores = {12, 14, 16};
        String[] nomes = {"Pequeno", "Normal", "Grande"};
        for (int i = 0; i < 3; i++) {
            var r = new JRadioButton(nomes[i]);
            r.setOpaque(false);
            r.setSelected(Tema.fonte() == valores[i]);
            int v = valores[i];
            r.addActionListener(e -> { Tema.fonte(v); Tema.instalar(); shell.recarregar("Aparência"); });
            grupo.add(r);
            tamanhos.add(r);
        }
        tamanhos.add(Ui.suave("A mudança é aplicada na hora."));
        return colunas(cartao("Tema", "Escolha o que é mais confortável para seus olhos.", temas), cartao("Tamanho do texto", "Aumente se tiver dificuldade para ler.", tamanhos));
    }

    private JComponent blocoTema(String nome, String icone, boolean escuroAlvo) {
        boolean sel = Tema.escuro == escuroAlvo;
        var b = new JButton("<html><b>" + nome + "</b></html>", Icones.de(icone, 26));
        b.setHorizontalTextPosition(SwingConstants.CENTER);
        b.setVerticalTextPosition(SwingConstants.BOTTOM);
        b.setIconTextGap(8);
        b.setPreferredSize(new Dimension(140, 100));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.putClientProperty("FlatLaf.style", "arc:18;borderWidth:2;borderColor:" + hex(sel ? Tema.ROSA : Tema.BORDA) + ";background:" + (escuroAlvo ? "#26232D" : "#FFFFFF") + ";foreground:" + (escuroAlvo ? "#F4EAF0" : "#302B30") + ";hoverBackground:" + (escuroAlvo ? "#302C39" : "#F6E6EC"));
        b.setForeground(escuroAlvo ? Color.decode("#F4EAF0") : Color.decode("#302B30"));
        b.addActionListener(e -> { if (Tema.escuro != escuroAlvo) { Tema.definirEscuro(escuroAlvo); shell.recarregar("Aparência"); } });
        return b;
    }

    // ---------------- Backup ----------------
    private JComponent backup() {
        String tamanho = "—";
        try { tamanho = Math.max(1, Files.size(Database.arquivo()) / 1024) + " KB"; } catch (Exception ignored) { }
        var info = new JPanel(new GridLayout(0, 1, 0, 4));
        info.setOpaque(false);
        info.add(Ui.suave("Banco de dados em uso (" + tamanho + "):"));
        var caminho = new JTextField(Database.arquivo().toString());
        caminho.setEditable(false);
        caminho.setColumns(8);
        caminho.setCaretPosition(0);
        info.add(caminho);
        var abrir = Ui.botao("Abrir pasta", "pasta");
        abrir.addActionListener(e -> {
            try { Desktop.getDesktop().open(Database.arquivo().getParent().toFile()); } catch (Exception x) { Dialogos.erro(this, new IllegalArgumentException("Não foi possível abrir a pasta neste computador.")); }
        });
        var criar = Ui.primario("Criar backup", "baixar");
        criar.addActionListener(e -> criarBackup());
        var restaurar = Ui.botao("Restaurar backup", "restaurar");
        restaurar.addActionListener(e -> restaurarBackup());
        restaurar.setText("Restaurar");
        var btns = new Ui.Linha(false);
        btns.add(criar); btns.add(restaurar); btns.add(abrir);
        var form = new Ui.Form().extra(info).extra(btns);
        var card1 = cartao("Cópia de segurança", "Clientes, agenda, usuários e financeiro em um único arquivo.", form.pronto(0));
        var dl = new ArrayList<JComponent>();
        for (String t : new String[]{"• Faça um backup ao fim de cada semana e guarde em outro lugar (pen drive ou nuvem).", "• Ao restaurar, o banco atual é preservado em uma cópia “antes-da-restauracao”.", "• Restaure com uma única janela do sistema aberta.", "• Depois de restaurar, você precisará entrar novamente."}) {
            dl.add(texto(t, false));
        }
        return empilhar(card1, cartao("Boas práticas", null, pilha(dl.toArray(new JComponent[0]))));
    }

    private void criarBackup() {
        try {
            var f = new JFileChooser();
            f.setSelectedFile(new java.io.File("beautiful-studio-backup-" + LocalDate.now() + ".db"));
            if (f.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            var p = f.getSelectedFile().toPath();
            if (!p.getFileName().toString().contains(".")) p = p.resolveSibling(p.getFileName() + ".db");
            op.backup(p);
            Dialogos.aviso(this, "Backup criado.");
        } catch (Exception x) { Dialogos.erro(this, x); }
    }

    private void restaurarBackup() {
        var f = new JFileChooser();
        f.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Backup do Beautiful Studio (*.db)", "db"));
        if (f.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        if (!Tema.confirmar(this, "Substituir TODOS os dados atuais pelo backup selecionado?\nUma cópia do banco atual será guardada antes.", "Restaurar")) return;
        try {
            var copia = op.restaurar(f.getSelectedFile().toPath());
            JOptionPane.showMessageDialog(this, "Backup restaurado.\nCópia do banco anterior: " + copia + "\n\nEntre novamente para continuar.", "Restauração concluída", JOptionPane.INFORMATION_MESSAGE);
            shell.sair();
        } catch (Exception x) { Dialogos.erro(this, x); }
    }

    // ---------------- Lixeira ----------------
    private JComponent lixeira() {
        var tabs = new JTabbedPane();
        for (var t : Cadastro.Tipo.values()) if (cc.service().podeEditar(t)) tabs.addTab(t.titulo, new CadastroPanel(cc, op, t, true));
        return tabs;
    }

    // ---------------- Ajuda e sobre ----------------
    private JComponent ajuda() {
        var atalhos = new JPanel(new GridLayout(0, 2, 16, 8));
        atalhos.setOpaque(false);
        String[][] a = {{"Ctrl + N", "Criar novo registro"}, {"Ctrl + F", "Buscar na lista"}, {"Enter", "Editar o item"}, {"Delete", "Excluir o item"}, {"Esc", "Fechar formulário"}, {"Ctrl + 1 … 9", "Ir ao módulo"}};
        for (var l : a) {
            var k = new Ui.Chip(l[0], Tema.ROSA);
            var w = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            w.setOpaque(false);
            w.add(k);
            atalhos.add(w);
            atalhos.add(new JLabel(l[1]));
        }
        var pl = new ArrayList<JComponent>();
        String[] p = {"1. Em Configurações, ajuste nome e logomarca do salão.", "2. Cadastre profissionais (com comissão), serviços (preço e duração) e clientes.", "3. Na Agenda, crie o agendamento: duração, valor e comissão vêm dos cadastros.", "4. Ao atender, use “Atualizar status” até Finalizar e escolha a forma de pagamento.", "5. A entrada no Financeiro e a comissão são geradas sozinhas; pague em Comissões.", "6. Faça backup com frequência."};
        for (String s : p) pl.add(texto(s, false));
        var passos = pilha(pl.toArray(new JComponent[0]));
        var sobre = new JPanel(new GridLayout(0, 1, 0, 4));
        sobre.setOpaque(false);
        sobre.add(new JLabel("Beautiful Studio " + VERSAO));
        sobre.add(Ui.suave("Gestão de beleza · Java 21 · SQLite · FlatLaf"));
        sobre.add(Ui.suave("Funciona sem internet; os dados ficam neste computador."));
        sobre.add(Ui.suave("Banco: " + Database.arquivo()));
        var linha1 = colunas(cartao("Atalhos de teclado", null, atalhos), cartao("Passo a passo", "Do cadastro ao caixa.", passos));
        return empilhar(linha1, cartao("Sobre o sistema", null, sobre));
    }
}
