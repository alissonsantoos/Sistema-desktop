package br.com.beautifulstudio.view;

import br.com.beautifulstudio.service.OperacaoService;

import javax.swing.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Comissões por atendimento finalizado; permite pagar várias de uma vez. */
public class ComissoesPanel extends PainelTabela {

    private static final int C_PROF = 1, C_VALOR = 3, C_STATUS = 4;
    private static final String[] FORMAS = {"PIX", "DINHEIRO", "DEBITO", "CREDITO"};

    private final OperacaoService op;
    private final boolean escreve;
    private final JComboBox<String> estado = Ui.combo("Pendentes", "Pagas", "Todas");
    private final JComboBox<String> prof = Ui.combo("Todos os profissionais");
    private final JButton pagar = Ui.primario("Pagar selecionadas", "dinheiro");
    private final Ui.Kpi kPend = new Ui.Kpi("A pagar", "percentual", Tema.ALERTA);
    private final Ui.Kpi kPaga = new Ui.Kpi("Já pago", "check", Tema.SUCESSO);
    private boolean carregando;

    public ComissoesPanel(OperacaoService op) {
        super("Comissões", "percentual", new String[]{"ID", "Profissional", "Atendimento", "Valor", "Status"}, "Buscar profissional...");
        setName("comissoes");
        this.op = op;
        escreve = op.podeEscrever("Comissões");
        tabela.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        filtros.add(estado);
        filtros.add(prof);
        if (escreve) acoes.add(pagar);
        acoes.add(botaoExportar());
        inserirKpis(Ui.linhaKpis(kPend, kPaga));
        estado.addActionListener(e -> atualizar());
        prof.addActionListener(e -> { if (!carregando) atualizar(); });
        pagar.addActionListener(e -> pagar());
        larguras(220, 160, 110, 120);
        sorter.setSortKeys(List.of(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
        recarregar();
    }

    @Override protected void filtrosExtras(List<RowFilter<Object, Object>> lista) {
        if (estado.getSelectedIndex() < 2) {
            String alvo = estado.getSelectedIndex() == 0 ? "PENDENTE" : "PAGO";
            lista.add(new RowFilter<>() {
                @Override public boolean include(Entry<? extends Object, ? extends Object> e) {
                    return ((Formatos.Rotulo) e.getValue(C_STATUS)).codigo().equals(alvo);
                }
            });
        }
        if (prof.getSelectedIndex() > 0) lista.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote((String) prof.getSelectedItem()) + "$", C_PROF));
    }

    @Override protected void resumir() {
        long pend = 0, paga = 0;
        int qp = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            if (prof.getSelectedIndex() > 0 && !model.getValueAt(i, C_PROF).equals(prof.getSelectedItem())) continue;
            long v = ((Formatos.Moeda) model.getValueAt(i, C_VALOR)).centavos();
            if (((Formatos.Rotulo) model.getValueAt(i, C_STATUS)).codigo().equals("PENDENTE")) { pend += v; qp++; } else paga += v;
        }
        kPend.definir(Formatos.moeda(pend), qp + " comissão(ões) pendente(s)");
        kPaga.definir(Formatos.moeda(paga), "total já pago");
    }

    @Override protected void selecaoMudou() {
        if (pagar == null) return;
        long n = pendentesSelecionadas().size();
        pagar.setEnabled(n > 0);
        pagar.setText(n > 1 ? "Pagar " + n + " selecionadas" : "Pagar comissão");
    }

    @Override protected String vazioTitulo() { return "Nenhuma comissão ainda"; }
    @Override protected String vazioSub() { return "Elas são geradas quando um atendimento é finalizado."; }

    private List<Integer> pendentesSelecionadas() {
        var l = new ArrayList<Integer>();
        for (int v : tabela.getSelectedRows()) {
            int m = tabela.convertRowIndexToModel(v);
            if (((Formatos.Rotulo) model.getValueAt(m, C_STATUS)).codigo().equals("PENDENTE")) l.add(m);
        }
        return l;
    }

    private void recarregar() {
        try {
            carregando = true;
            String atual = (String) prof.getSelectedItem();
            var nomes = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
            var rows = new ArrayList<Object[]>();
            for (var r : op.listar("Comissões")) {
                nomes.add(r[1].toString());
                rows.add(new Object[]{((Number) r[0]).longValue(), r[1], new Formatos.DataHora(LocalDateTime.parse(r[2].toString())), new Formatos.Moeda(((Number) r[3]).longValue()), Formatos.Rotulo.de(r[4].toString())});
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

    private void pagar() {
        var linhas = pendentesSelecionadas();
        if (linhas.isEmpty() || !escreve) return;
        long total = 0;
        var ids = new ArrayList<Long>();
        for (int m : linhas) {
            ids.add(((Number) model.getValueAt(m, 0)).longValue());
            total += ((Formatos.Moeda) model.getValueAt(m, C_VALOR)).centavos();
        }
        var forma = new JComboBox<>(new String[]{"Pix", "Dinheiro", "Débito", "Crédito"});
        var f = new Ui.Form().campo("Forma de pagamento", forma);
        long soma = total;
        boolean ok = Dialogos.formulario(this, "Pagar comissões", ids.size() + " comissão(ões) · total " + Formatos.moeda(soma) + ". Será registrada uma saída no Financeiro para cada uma.",
            f.pronto(420), "Confirmar pagamento", () -> op.pagarVarias(ids, FORMAS[forma.getSelectedIndex()]));
        if (ok) {
            recarregar();
            Dialogos.aviso(this, "Pagamento registrado.");
        }
    }
}
