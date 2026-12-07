package br.com.beautifulstudio.service;

import br.com.beautifulstudio.config.Database;
import br.com.beautifulstudio.dao.OperacaoDAO;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Agenda, financeiro e comissões. Toda regra de negócio e autorização ficam aqui. */
public class OperacaoService {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final Set<String> FORMAS = Set.of("DINHEIRO", "PIX", "DEBITO", "CREDITO");
    private static final Map<String, List<String>> PROXIMOS = Map.of(
        "AGENDADO", List.of("CONFIRMADO", "EM_ATENDIMENTO", "FINALIZADO", "CANCELADO", "NAO_COMPARECEU"),
        "CONFIRMADO", List.of("EM_ATENDIMENTO", "FINALIZADO", "CANCELADO", "NAO_COMPARECEU"),
        "EM_ATENDIMENTO", List.of("FINALIZADO", "CANCELADO"));

    private final OperacaoDAO d = new OperacaoDAO();
    private final StudioService auth;

    public OperacaoService(StudioService a) { auth = a; }

    public static List<String> proximos(String atual) { return PROXIMOS.getOrDefault(atual, List.of()); }

    public boolean podeEscrever(String modulo) { return auth.permite(modulo, true); }

    public List<Object[]> listar(String tipo) throws Exception {
        auth.exigir(tipo, false);
        return d.consulta(switch (tipo) {
            case "Agenda" -> "SELECT a.id,a.inicio,a.fim,c.nome,p.nome,s.nome,a.valor,a.status FROM agendamentos a JOIN clientes c ON c.id=a.cliente_id JOIN profissionais p ON p.id=a.profissional_id JOIN servicos s ON s.id=a.servico_id ORDER BY a.inicio DESC";
            case "Financeiro" -> "SELECT id,data,descricao,tipo,valor,forma FROM movimentacoes ORDER BY id DESC";
            case "Comissões" -> "SELECT co.id,p.nome,a.inicio,co.valor,CASE co.pago WHEN 1 THEN 'PAGO' ELSE 'PENDENTE' END FROM comissoes co JOIN profissionais p ON p.id=co.profissional_id JOIN agendamentos a ON a.id=co.agendamento_id ORDER BY co.id DESC";
            default -> throw new IllegalArgumentException("Módulo inválido");
        });
    }

    /** Clientes e profissionais ativos: {id, nome}. */
    public List<Object[]> opcoes(String tipo) throws Exception {
        auth.exigir("Agenda", false);
        String t = switch (tipo) {
            case "Clientes" -> "clientes";
            case "Profissionais" -> "profissionais";
            default -> throw new IllegalArgumentException();
        };
        return d.consulta("SELECT id,nome FROM " + t + " WHERE excluido_em IS NULL ORDER BY nome");
    }

    /** Serviços ativos: {id, nome, valor_centavos, duracao_min}. */
    public List<Object[]> servicos() throws Exception {
        auth.exigir("Agenda", false);
        return d.consulta("SELECT id,nome,valor_centavos,duracao_min FROM servicos WHERE excluido_em IS NULL ORDER BY nome");
    }

    /** Atendimentos do cliente: {inicio, serviço, profissional, valor, status}. */
    public List<Object[]> historicoCliente(long cliente) throws Exception {
        auth.exigir("Clientes", false);
        auth.exigir("Agenda", false);
        return d.consulta("SELECT a.inicio,s.nome,p.nome,a.valor,a.status FROM agendamentos a JOIN servicos s ON s.id=a.servico_id JOIN profissionais p ON p.id=a.profissional_id WHERE a.cliente_id=? ORDER BY a.inicio DESC", cliente);
    }

    private static LocalDateTime lerData(String data) {
        try {
            return LocalDateTime.parse(data.trim().replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data ou hora inválida.");
        }
    }

    private void verificarConflito(java.sql.Connection c, Object prof, LocalDateTime ini, LocalDateTime fim, long ignorar) throws Exception {
        var conflito = d.consulta(c, "SELECT inicio,fim FROM agendamentos WHERE profissional_id=? AND id<>? AND status NOT IN ('CANCELADO','NAO_COMPARECEU') AND inicio<? AND fim>?",
            prof, ignorar, fim.format(ISO), ini.format(ISO));
        if (!conflito.isEmpty()) {
            var i = LocalDateTime.parse(conflito.get(0)[0].toString());
            var f = LocalDateTime.parse(conflito.get(0)[1].toString());
            throw new IllegalArgumentException("Conflito: o profissional já tem atendimento em " + i.format(DateTimeFormatter.ofPattern("dd/MM")) + " das " + i.toLocalTime() + " às " + f.toLocalTime() + ".");
        }
    }

    /** Um procedimento de um agendamento: quem executa e qual serviço. */
    public record Item(long profissional, long servico) {}

    public void agendar(long cliente, long prof, long serv, String data) throws Exception {
        agendarVarios(cliente, List.of(new Item(prof, serv)), data, false);
    }

    /**
     * Cria vários procedimentos para o mesmo cliente de uma vez (tudo ou nada).
     * Em sequência, cada um começa quando o anterior termina; se {@code simultaneo}, todos começam no mesmo horário
     * (só é possível com profissionais diferentes — o conflito de horário continua valendo).
     */
    public void agendarVarios(long cliente, List<Item> itens, String data, boolean simultaneo) throws Exception {
        auth.exigir("Agenda", true);
        if (itens == null || itens.isEmpty()) throw new IllegalArgumentException("Inclua ao menos um procedimento.");
        if (itens.size() > 8) throw new IllegalArgumentException("No máximo 8 procedimentos por agendamento.");
        var inicio = lerData(data);
        d.transacao(c -> {
            if (d.consulta(c, "SELECT id FROM clientes WHERE id=? AND excluido_em IS NULL", cliente).isEmpty())
                throw new IllegalArgumentException("Cadastro indisponível.");
            var cursor = inicio;
            for (var item : itens) {
                var s = d.consulta(c, "SELECT valor_centavos,duracao_min FROM servicos WHERE id=? AND excluido_em IS NULL", item.servico());
                var p = d.consulta(c, "SELECT comissao_bp FROM profissionais WHERE id=? AND excluido_em IS NULL", item.profissional());
                if (s.isEmpty() || p.isEmpty()) throw new IllegalArgumentException("Cadastro indisponível.");
                var fim = cursor.plusMinutes(((Number) s.get(0)[1]).longValue());
                verificarConflito(c, item.profissional(), cursor, fim, 0);
                d.executar(c, "INSERT INTO agendamentos(cliente_id,profissional_id,servico_id,inicio,fim,valor,comissao_bp) VALUES(?,?,?,?,?,?,?)",
                    cliente, item.profissional(), item.servico(), cursor.format(ISO), fim.format(ISO), s.get(0)[0], p.get(0)[0]);
                if (!simultaneo) cursor = fim;
            }
        });
    }

    public void reagendar(long id, String data) throws Exception {
        auth.exigir("Agenda", true);
        var inicio = lerData(data);
        d.transacao(c -> {
            var rows = d.consulta(c, "SELECT status,inicio,fim,profissional_id FROM agendamentos WHERE id=?", id);
            if (rows.isEmpty()) throw new IllegalArgumentException("Agendamento inexistente.");
            var r = rows.get(0);
            if (!Set.of("AGENDADO", "CONFIRMADO").contains(r[0].toString()))
                throw new IllegalArgumentException("Só é possível reagendar atendimentos agendados ou confirmados.");
            long dur = Duration.between(LocalDateTime.parse(r[1].toString()), LocalDateTime.parse(r[2].toString())).toMinutes();
            var fim = inicio.plusMinutes(dur);
            verificarConflito(c, r[3], inicio, fim, id);
            d.executar(c, "UPDATE agendamentos SET inicio=?,fim=? WHERE id=?", inicio.format(ISO), fim.format(ISO), id);
        });
    }

    public void status(long id, String novo, String forma) throws Exception {
        auth.exigir("Agenda", true);
        d.transacao(c -> {
            var rows = d.consulta(c, "SELECT status,valor,comissao_bp,profissional_id FROM agendamentos WHERE id=?", id);
            if (rows.isEmpty()) throw new IllegalArgumentException("Agendamento inexistente.");
            var r = rows.get(0);
            if (!proximos(r[0].toString()).contains(novo)) throw new IllegalArgumentException("Transição de status inválida.");
            if (novo.equals("FINALIZADO")) {
                validarForma(forma);
                long v = ((Number) r[1]).longValue(), bp = ((Number) r[2]).longValue();
                if (v > 0) d.executar(c, "INSERT INTO movimentacoes(descricao,tipo,valor,forma,agendamento_id) VALUES(?,'ENTRADA',?,?,?)", "Atendimento #" + id, v, forma, id);
                d.executar(c, "INSERT INTO comissoes(agendamento_id,profissional_id,valor) VALUES(?,?,?)", id, r[3], (v * bp + 5000) / 10000);
            }
            d.executar(c, "UPDATE agendamentos SET status=? WHERE id=?", novo, id);
        });
    }

    private void validarForma(String f) {
        if (!FORMAS.contains(f)) throw new IllegalArgumentException("Forma de pagamento inválida.");
    }

    public void movimento(String desc, String tipo, String valor, String forma) throws Exception {
        auth.exigir("Financeiro", true);
        validarForma(forma);
        long v;
        try {
            v = new BigDecimal(valor.trim().replace(',', '.')).movePointRight(2).longValueExact();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Informe um valor válido, com até duas casas decimais.");
        }
        desc = desc.trim();
        if (v <= 0 || desc.isEmpty() || desc.length() > 150 || !Set.of("ENTRADA", "SAIDA").contains(tipo))
            throw new IllegalArgumentException("Informe descrição (até 150 caracteres) e valor maior que zero.");
        String descricao = desc;
        d.transacao(c -> d.executar(c, "INSERT INTO movimentacoes(descricao,tipo,valor,forma) VALUES(?,?,?,?)", descricao, tipo, v, forma));
    }

    public void pagar(long id, String forma) throws Exception { pagarVarias(List.of(id), forma); }

    /** Paga várias comissões na mesma transação (uma saída por comissão). */
    public void pagarVarias(List<Long> ids, String forma) throws Exception {
        auth.exigir("Comissões", true);
        validarForma(forma);
        if (ids.isEmpty()) throw new IllegalArgumentException("Selecione ao menos uma comissão.");
        d.transacao(c -> {
            for (long id : ids) {
                var r = d.consulta(c, "SELECT valor FROM comissoes WHERE id=? AND pago=0", id);
                if (r.isEmpty()) throw new IllegalArgumentException("Comissão #" + id + " já foi paga ou não existe.");
                long v = ((Number) r.get(0)[0]).longValue();
                if (v > 0) d.executar(c, "INSERT INTO movimentacoes(descricao,tipo,valor,forma) VALUES(?,'SAIDA',?,?)", "Comissão #" + id, v, forma);
                d.executar(c, "UPDATE comissoes SET pago=1 WHERE id=?", id);
            }
        });
    }

    public void backup(Path destino) throws Exception {
        auth.exigirAdmin();
        if (Files.exists(destino)) throw new IllegalArgumentException("Escolha um arquivo novo.");
        try (var c = Database.open(); var s = c.prepareStatement("VACUUM INTO ?")) {
            s.setString(1, destino.toAbsolutePath().toString());
            s.execute();
        }
    }

    /**
     * Restaura um backup: valida o arquivo, guarda uma cópia do banco atual e substitui o banco.
     * @return caminho da cópia de segurança do banco que estava em uso
     */
    public Path restaurar(Path origem) throws Exception {
        auth.exigirAdmin();
        if (!Files.isRegularFile(origem)) throw new IllegalArgumentException("Arquivo não encontrado.");
        Path atual = Database.arquivo();
        if (Files.isSameFile(origem, atual)) throw new IllegalArgumentException("Escolha um arquivo de backup, não o banco em uso.");
        try (var c = DriverManager.getConnection("jdbc:sqlite:" + origem.toAbsolutePath()); var s = c.createStatement()) {
            try (var r = s.executeQuery("PRAGMA integrity_check")) {
                if (!r.next() || !"ok".equals(r.getString(1))) throw new IllegalArgumentException("O arquivo está corrompido.");
            }
            try (var r = s.executeQuery("SELECT count(*) FROM sqlite_master WHERE type='table' AND name IN ('usuarios','estabelecimento','clientes','profissionais','servicos','agendamentos','movimentacoes','comissoes')")) {
                if (r.getInt(1) != 8) throw new IllegalArgumentException("O arquivo não é um backup do Beautiful Studio.");
            }
            try (var r = s.executeQuery("SELECT count(*) FROM usuarios WHERE perfil='ADMIN'")) {
                if (r.getInt(1) < 1) throw new IllegalArgumentException("O backup não possui conta de administrador.");
            }
        } catch (java.sql.SQLException e) {
            throw new IllegalArgumentException("O arquivo não é um banco SQLite válido.");
        }
        Path seguranca = atual.resolveSibling("antes-da-restauracao-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".db");
        try (var c = Database.open(); var s = c.prepareStatement("VACUUM INTO ?")) {
            s.setString(1, seguranca.toString());
            s.execute();
        }
        Path temp = atual.resolveSibling("restauracao.tmp");
        Files.copy(origem, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        for (String ext : new String[]{"-journal", "-wal", "-shm"}) Files.deleteIfExists(atual.resolveSibling(atual.getFileName() + ext));
        Files.move(temp, atual, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Database.init();
        return seguranca;
    }
}
