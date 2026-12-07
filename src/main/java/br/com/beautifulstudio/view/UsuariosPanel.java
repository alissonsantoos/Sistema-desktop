package br.com.beautifulstudio.view;

import br.com.beautifulstudio.service.UsuarioService;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

/** Contas de acesso (somente administrador). */
public class UsuariosPanel extends PainelTabela implements Criavel {

    private static final int C_NOME = 1, C_EMAIL = 2, C_PERFIL = 3, C_STATUS = 4;
    private final UsuarioService s;
    private final JButton novo = Ui.primario("Novo usuário", "mais");
    private final JButton editar = Ui.botao("Editar", "editar");
    private final JButton senha = Ui.botao("Redefinir senha", "cadeado");
    private final JButton ativo = Ui.botao("Desativar", "x");

    public UsuariosPanel(UsuarioService s) {
        super("Usuários e permissões", "pessoas", new String[]{"ID", "Nome", "E-mail", "Perfil", "Status"}, "Buscar nome ou e-mail");
        setName("usuarios");
        this.s = s;
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        semTitulo();
        acoes.add(novo);
        acoes.add(editar);
        acoes.add(senha);
        acoes.add(ativo);
        novo.addActionListener(e -> novo());
        editar.addActionListener(e -> editar());
        senha.addActionListener(e -> redefinir());
        ativo.addActionListener(e -> alternarAtivo());
        acaoPadrao(this::editar);
        larguras(200, 240, 130, 100);
        var legenda = Ui.suave("Administrador: tudo  ·  Recepção: clientes e agenda  ·  Financeiro: caixa e comissões");
        add(legenda, BorderLayout.SOUTH);
        recarregar();
    }

    @Override protected String vazioTitulo() { return "Nenhum usuário"; }

    @Override protected void selecaoMudou() {
        if (ativo == null) return;
        boolean sel = tabela.getSelectedRow() >= 0;
        editar.setEnabled(sel);
        senha.setEnabled(sel && !perfil().equals("ADMIN"));
        ativo.setEnabled(sel && !perfil().equals("ADMIN"));
        boolean inativo = sel && ((Formatos.Rotulo) valorSelecionado(C_STATUS)).codigo().equals("INATIVO");
        ativo.setText(inativo ? "Ativar" : "Desativar");
        ativo.setIcon(Icones.de(inativo ? "check" : "x", 18));
    }

    private String perfil() {
        var v = valorSelecionado(C_PERFIL);
        return v == null ? "" : ((Formatos.Rotulo) v).codigo();
    }

    private void recarregar() {
        try {
            var rows = new ArrayList<Object[]>();
            for (var r : s.listar()) {
                String nome = r[1] == null || r[1].toString().isBlank() ? "—" : r[1].toString();
                rows.add(new Object[]{((Number) r[0]).longValue(), nome, r[2], Formatos.Rotulo.de(r[3].toString()), Formatos.Rotulo.de(r[4].toString())});
            }
            linhas(rows);
        } catch (Exception e) {
            Dialogos.erro(this, e);
        }
    }

    @Override public void novo() {
        var n = new JTextField();
        var e = new JTextField();
        var p = new JPasswordField();
        var c = new JPasswordField();
        Campos.limite(n, 80);
        Campos.limite(e, 100);
        Campos.limite(p, 35);
        Campos.limite(c, 35);
        e.putClientProperty("JTextField.placeholderText", "nome@email.com");
        var perfil = new JComboBox<>(new String[]{"Recepção", "Financeiro"});
        var cods = new String[]{"RECEPCAO", "FINANCEIRO"};
        var f = new Ui.Form().campo("Nome *", n).campo("E-mail (usado para entrar) *", e).campo("Perfil de acesso", perfil).campos("Senha (8 a 35 caracteres) *", p, "Confirmar senha *", c);
        boolean ok = Dialogos.formulario(this, "Novo usuário", null, f.pronto(500), "Criar usuário", () -> {
            if (!java.util.Arrays.equals(p.getPassword(), c.getPassword())) throw new IllegalArgumentException("As senhas não coincidem.");
            s.criar(n.getText(), e.getText(), p.getPassword(), cods[perfil.getSelectedIndex()]);
        });
        p.setText("");
        c.setText("");
        if (ok) { recarregar(); Dialogos.aviso(this, "Usuário criado."); }
    }

    private void editar() {
        Object id = idSelecionado();
        if (id == null) return;
        String nomeAtual = String.valueOf(valorSelecionado(C_NOME));
        var n = new JTextField(nomeAtual.equals("—") ? "" : nomeAtual);
        var e = new JTextField(String.valueOf(valorSelecionado(C_EMAIL)));
        Campos.limite(n, 80);
        Campos.limite(e, 100);
        boolean admin = perfil().equals("ADMIN");
        var perfil = new JComboBox<>(admin ? new String[]{"Administrador"} : new String[]{"Recepção", "Financeiro"});
        var cods = admin ? new String[]{"ADMIN"} : new String[]{"RECEPCAO", "FINANCEIRO"};
        if (!admin) perfil.setSelectedIndex(perfil().equals("FINANCEIRO") ? 1 : 0);
        var f = new Ui.Form().campo("Nome *", n).campo("E-mail *", e).campo("Perfil de acesso", perfil);
        boolean ok = Dialogos.formulario(this, "Editar usuário", null, f.pronto(460), "Salvar", () ->
            s.editar(((Number) id).longValue(), n.getText(), e.getText(), cods[perfil.getSelectedIndex()]));
        if (ok) { recarregar(); Dialogos.aviso(this, "Usuário atualizado."); }
    }

    private void alternarAtivo() {
        Object id = idSelecionado();
        if (id == null) return;
        boolean ativar = ((Formatos.Rotulo) valorSelecionado(C_STATUS)).codigo().equals("INATIVO");
        if (!Tema.confirmar(this, (ativar ? "Reativar o acesso de " : "Bloquear o acesso de ") + valorSelecionado(C_EMAIL) + "?", ativar ? "Ativar" : "Desativar")) return;
        try {
            s.ativo(((Number) id).longValue(), ativar);
            recarregar();
            Dialogos.aviso(this, ativar ? "Acesso reativado." : "Acesso bloqueado.");
        } catch (Exception x) {
            Dialogos.erro(this, x);
        }
    }

    private void redefinir() {
        Object id = idSelecionado();
        if (id == null) return;
        var p = new JPasswordField();
        var c = new JPasswordField();
        Campos.limite(p, 35);
        Campos.limite(c, 35);
        var f = new Ui.Form().campo("Nova senha (8 a 35 caracteres)", p).campo("Confirmar nova senha", c);
        boolean ok = Dialogos.formulario(this, "Redefinir senha", valorSelecionado(C_EMAIL).toString(), f.pronto(420), "Redefinir", () -> {
            if (!java.util.Arrays.equals(p.getPassword(), c.getPassword())) throw new IllegalArgumentException("As senhas não coincidem.");
            s.redefinir(((Number) id).longValue(), p.getPassword());
        });
        p.setText("");
        c.setText("");
        if (ok) Dialogos.aviso(this, "Senha redefinida.");
    }
}
