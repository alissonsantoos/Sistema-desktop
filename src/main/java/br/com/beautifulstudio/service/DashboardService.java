package br.com.beautifulstudio.service;

import br.com.beautifulstudio.dao.OperacaoDAO;

import java.time.LocalDate;
import java.util.List;

/** Indicadores do painel inicial (somente administrador). */
public class DashboardService {

    public record Resumo(int atendimentosHoje, int finalizadosHoje, long faturamentoHoje, long saldoMes, long comissoesPendentes, int comissoesQtd) {}

    private final OperacaoDAO d = new OperacaoDAO();
    private final StudioService auth;

    public DashboardService(StudioService a) { auth = a; }

    private static long n(Object o) { return o == null ? 0 : ((Number) o).longValue(); }

    public Resumo resumo() throws Exception {
        auth.exigirAdmin();
        var ag = d.consulta("SELECT count(*),COALESCE(SUM(status='FINALIZADO'),0) FROM agendamentos WHERE date(inicio)=date('now','localtime') AND status NOT IN ('CANCELADO','NAO_COMPARECEU')").get(0);
        long fat = n(d.consulta("SELECT COALESCE(SUM(valor),0) FROM movimentacoes WHERE tipo='ENTRADA' AND date(data)=date('now','localtime')").get(0)[0]);
        var mes = d.consulta("SELECT COALESCE(SUM(CASE tipo WHEN 'ENTRADA' THEN valor END),0),COALESCE(SUM(CASE tipo WHEN 'SAIDA' THEN valor END),0) FROM movimentacoes WHERE strftime('%Y-%m',data)=strftime('%Y-%m','now','localtime')").get(0);
        var com = d.consulta("SELECT COALESCE(SUM(valor),0),count(*) FROM comissoes WHERE pago=0").get(0);
        return new Resumo((int) n(ag[0]), (int) n(ag[1]), fat, n(mes[0]) - n(mes[1]), n(com[0]), (int) n(com[1]));
    }

    /** {id, inicio, cliente, serviço, profissional, status} dos atendimentos de hoje, em ordem de horário. */
    public List<Object[]> agendaHoje() throws Exception {
        auth.exigirAdmin();
        return d.consulta("SELECT a.id,a.inicio,c.nome,s.nome,p.nome,a.status FROM agendamentos a JOIN clientes c ON c.id=a.cliente_id JOIN servicos s ON s.id=a.servico_id JOIN profissionais p ON p.id=a.profissional_id WHERE date(a.inicio)=date('now','localtime') ORDER BY a.inicio");
    }

    /** Entradas dos últimos 7 dias (mais antigo primeiro); índice 6 é hoje. */
    public long[] faturamentoSemana() throws Exception {
        auth.exigirAdmin();
        long[] v = new long[7];
        LocalDate hoje = LocalDate.now();
        for (var r : d.consulta("SELECT date(data),SUM(valor) FROM movimentacoes WHERE tipo='ENTRADA' AND date(data)>=date('now','localtime','-6 days') GROUP BY date(data)")) {
            long dias = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(r[0].toString()), hoje);
            if (dias >= 0 && dias < 7) v[6 - (int) dias] = n(r[1]);
        }
        return v;
    }

    /** {profissional, total pendente, quantidade}. */
    public List<Object[]> comissoesPendentes() throws Exception {
        auth.exigirAdmin();
        return d.consulta("SELECT p.nome,SUM(co.valor),count(*) FROM comissoes co JOIN profissionais p ON p.id=co.profissional_id WHERE co.pago=0 GROUP BY p.id ORDER BY 2 DESC LIMIT 6");
    }

    /** {nome, dia} dos clientes que fazem aniversário no mês. */
    public List<Object[]> aniversariantes() throws Exception {
        auth.exigirAdmin();
        return d.consulta("SELECT nome,CAST(substr(nascimento,9,2) AS INTEGER) FROM clientes WHERE excluido_em IS NULL AND nascimento<>'' AND substr(nascimento,6,2)=strftime('%m','now','localtime') ORDER BY 2,nome LIMIT 8");
    }
}
