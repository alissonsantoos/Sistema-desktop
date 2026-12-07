package br.com.beautifulstudio.view;

import br.com.beautifulstudio.service.OperacaoService;

import javax.swing.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** Fluxo de caixa: entradas, saídas e saldo do período filtrado. */
public class FinanceiroPanel extends PainelTabela implements Criavel {

    private static final int C_DATA = 1, C_TIPO = 3, C_VALOR = 5;
    private static final String[] FORMAS = {"PIX", "DINHEIRO", "DEBITO", "CREDITO"};

    private final OperacaoService op;
    private final boolean escreve;
    private final JComboBox<String> periodo = Ui.combo("Hoje", "Esta semana", "Este mês", "Todos");
    private final JComboBox<String> tipo = Ui.combo("Entradas e saídas", "Somente entradas", "Somente saídas");
    private final JButton novo = Ui.primario("Novo lançamento", "mais");
    private final Ui.Kpi kEntradas = new Ui.Kpi("Entradas", "subir", Tema.SUCESSO);
    private final Ui.Kpi kSaidas = new Ui.Kpi("Saídas", "baixar", Tema.PERIGO);
    private final Ui.Kpi kSaldo = new Ui.Kpi("Saldo do período", "dinheiro", Tema.ROSA);

    public FinanceiroPanel(OperacaoService op) {
        super("Financeiro", "dinheiro", new String[]{"ID", "Data", "Descrição", "Tipo", "Forma", "Valor"}, "Buscar descrição...");
        setName("financeiro");
        this.op = op;
        escreve = op.podeEscrever("Financeiro");
        periodo.setSelectedIndex(2);
        filtros.add(periodo);
        filtros.add(tipo);
        if (escreve) acoes.add(novo);
        acoes.add(botaoExportar());
        inserirKpis(Ui.linhaKpis(kEntradas, kSaidas, kSaldo));
        periodo.addActionListener(e -> atualizar());
        tipo.addActionListener(e -> atualizar());
        novo.addActionListener(e -> novo());
        Tema.atalho(this, "ctrl N", this::novo);
        larguras(150, 330, 90, 100, 130);
        sorter.setSortKeys(List.of(new RowSorter.SortKey(0, SortOrder.DESCENDING)));
        recarregar();
    }

    @Override protected void filtrosExtras(List<RowFilter<Object, Object>> lista) {
        var hoje = LocalDate.now();
        LocalDate ini = switch (periodo.getSelectedIndex()) {
            case 0 -> hoje;
            case 1 -> hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case 2 -> hoje.withDayOfMonth(1);
            default -> null;
        };
        if (ini != null) {
            lista.add(new RowFilter<>() {
                @Override public boolean include(Entry<? extends Object, ? extends Object> e) {
                    return !((Formatos.DataHora) e.getValue(C_DATA)).valor().toLocalDate().isBefore(ini);
                }
            });
        }
        if (tipo.getSelectedIndex() > 0) {
            String alvo = tipo.getSelectedIndex() == 1 ? "ENTRADA" : "SAIDA";
            lista.add(new RowFilter<>() {
                @Override public boolean include(Entry<? extends Object, ? extends Object> e) {
                    return ((Formatos.Rotulo) e.getValue(C_TIPO)).codigo().equals(alvo);
                }
            });
        }
    }

    @Override protected void resumir() {
        long in = 0, out = 0;
        for (int i = 0; i < tabela.getRowCount(); i++) {
            var f = (Formatos.Fluxo) model.getValueAt(tabela.convertRowIndexToModel(i), C_VALOR);
            if (f.entrada()) in += f.centavos(); else out += f.centavos();
        }
        kEntradas.definir(Formatos.moeda(in), null);
        kSaidas.definir(Formatos.moeda(out), null);
        kSaldo.definir((in - out < 0 ? "− " : "") + Formatos.moeda(Math.abs(in - out)), in - out < 0 ? "saldo negativo" : "entradas − saídas");
    }

    @Override protected String vazioTitulo() { return "Nenhum lançamento ainda"; }
    @Override protected String vazioSub() { return "Atendimentos finalizados geram entradas automaticamente."; }
    @Override protected String vazioAcao() { return escreve ? "Novo lançamento" : null; }
    @Override protected void aoClicarVazio() { novo(); }

    private void recarregar() {
        try {
            var rows = new ArrayList<Object[]>();
            for (var r : op.listar("Financeiro")) {
                boolean entrada = r[3].equals("ENTRADA");
                rows.add(new Object[]{((Number) r[0]).longValue(), new Formatos.DataHora(LocalDateTime.parse(r[1].toString().replace(' ', 'T'))), r[2],
                    Formatos.Rotulo.de(r[3].toString()), Formatos.Rotulo.de(r[5].toString()).texto(), new Formatos.Fluxo(((Number) r[4]).longValue(), entrada)});
            }
            linhas(rows);
        } catch (Exception e) {
            Dialogos.erro(this, e);
        }
    }

    @Override public void novo() {
        if (!escreve) return;
        var tp = new JComboBox<>(new String[]{"Saída (despesa)", "Entrada (receita)"});
        var desc = new JTextField();
        var valor = new JTextField();
        var forma = new JComboBox<>(new String[]{"Pix", "Dinheiro", "Débito", "Crédito"});
        Campos.limite(desc, 150);
        Campos.mascara(valor, "moeda");
        desc.putClientProperty("JTextField.placeholderText", "Ex.: Aluguel, produtos, energia");
        valor.putClientProperty("JTextField.placeholderText", "0,00");
        var f = new Ui.Form().campo("Tipo", tp).campo("Descrição *", desc).campos("Valor (R$) *", valor, "Forma", forma);
        boolean ok = Dialogos.formulario(this, "Novo lançamento", null, f.pronto(440), "Registrar", () ->
            op.movimento(desc.getText(), tp.getSelectedIndex() == 0 ? "SAIDA" : "ENTRADA", valor.getText(), FORMAS[forma.getSelectedIndex()]));
        if (ok) {
            recarregar();
            Dialogos.aviso(this, "Lançamento registrado.");
        }
    }
}
