package br.com.beautifulstudio.view;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/** Tipos de valor para células de tabela: ordenam corretamente e se exibem formatados. */
public final class Formatos {

    private Formatos() {}

    public static final Locale BR = Locale.forLanguageTag("pt-BR");
    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    public static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");

    /** Alinhado à direita nas tabelas; csv() é o valor para planilhas. */
    public interface Numerico { String csv(); }

    public static String moeda(long centavos) {
        return NumberFormat.getCurrencyInstance(BR).format(BigDecimal.valueOf(centavos, 2)).replace('\u00a0', ' ');
    }

    public static String plano(long centavos) { return BigDecimal.valueOf(centavos, 2).toPlainString().replace('.', ','); }

    public record Moeda(long centavos) implements Comparable<Moeda>, Numerico {
        public String toString() { return moeda(centavos); }
        public String csv() { return plano(centavos); }
        public int compareTo(Moeda o) { return Long.compare(centavos, o.centavos); }
    }

    /** Valor com sinal e cor (entrada verde, saída vermelha). */
    public record Fluxo(long centavos, boolean entrada) implements Comparable<Fluxo>, Numerico {
        public String toString() { return (entrada ? "+ " : "− ") + moeda(centavos); }
        public String csv() { return (entrada ? "" : "-") + plano(centavos); }
        public int compareTo(Fluxo o) { return Long.compare(entrada ? centavos : -centavos, o.entrada ? o.centavos : -o.centavos); }
    }

    public record Minutos(int valor) implements Comparable<Minutos>, Numerico {
        public String toString() { return valor + " min"; }
        public String csv() { return String.valueOf(valor); }
        public int compareTo(Minutos o) { return Integer.compare(valor, o.valor); }
    }

    public record Percentual(long bp) implements Comparable<Percentual>, Numerico {
        public String toString() { return bp % 100 == 0 ? (bp / 100) + "%" : plano(bp) + "%"; }
        public String csv() { return plano(bp); }
        public int compareTo(Percentual o) { return Long.compare(bp, o.bp); }
    }

    public record DataHora(LocalDateTime valor) implements Comparable<DataHora> {
        public String toString() { return valor.format(DATA_HORA); }
        public int compareTo(DataHora o) { return valor.compareTo(o.valor); }
    }

    /** Intervalo de um atendimento, ex.: "03/12 09:00–09:45". */
    public record Horario(LocalDateTime inicio, LocalDateTime fim) implements Comparable<Horario> {
        public String toString() {
            String dia = inicio.getYear() == LocalDateTime.now().getYear() ? inicio.format(DIA_MES) : inicio.format(DATA);
            return dia + " " + inicio.toLocalTime() + "–" + fim.toLocalTime();
        }
        public int compareTo(Horario o) { return inicio.compareTo(o.inicio); }
    }

    private static final Map<String, String> TEXTOS = Map.ofEntries(
        Map.entry("AGENDADO", "Agendado"), Map.entry("CONFIRMADO", "Confirmado"), Map.entry("EM_ATENDIMENTO", "Em atendimento"),
        Map.entry("FINALIZADO", "Finalizado"), Map.entry("CANCELADO", "Cancelado"), Map.entry("NAO_COMPARECEU", "Não compareceu"),
        Map.entry("DINHEIRO", "Dinheiro"), Map.entry("PIX", "Pix"), Map.entry("DEBITO", "Débito"), Map.entry("CREDITO", "Crédito"),
        Map.entry("ENTRADA", "Entrada"), Map.entry("SAIDA", "Saída"), Map.entry("PAGO", "Pago"), Map.entry("PENDENTE", "Pendente"),
        Map.entry("ADMIN", "Administrador"), Map.entry("RECEPCAO", "Recepção"), Map.entry("FINANCEIRO", "Financeiro"),
        Map.entry("ATIVO", "Ativo"), Map.entry("INATIVO", "Inativo"));

    public static String texto(String codigo) { return TEXTOS.getOrDefault(codigo, codigo); }

    /** Código interno com texto amigável; nas tabelas aparece como etiqueta colorida. */
    public record Rotulo(String codigo, String texto) implements Comparable<Rotulo> {
        public static Rotulo de(String codigo) {
            String c = codigo.toUpperCase(Locale.ROOT);
            return new Rotulo(c, Formatos.texto(c));
        }
        public String toString() { return texto; }
        public int compareTo(Rotulo o) { return texto.compareToIgnoreCase(o.texto); }
    }

    /** Verbo da ação que leva a um status. */
    public static String acaoStatus(String novo) {
        return switch (novo) {
            case "CONFIRMADO" -> "Confirmar presença";
            case "EM_ATENDIMENTO" -> "Iniciar atendimento";
            case "FINALIZADO" -> "Finalizar e receber";
            case "CANCELADO" -> "Cancelar agendamento";
            case "NAO_COMPARECEU" -> "Marcar como não compareceu";
            default -> novo;
        };
    }
}
