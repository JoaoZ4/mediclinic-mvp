package br.com.mediclinic.model;

import br.com.mediclinic.exception.RegraDeNegocioException;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Período usado para filtrar o histórico. Cada constante sabe calcular a sua
 * própria data de corte (em vez de um if/switch espalhado pelo serviço).
 */
public enum PeriodoHistorico {

    UM_MES("1m", "Último mês"),
    TRES_MESES("3m", "Últimos 3 meses"),
    SEIS_MESES("6m", "Últimos 6 meses"),
    UM_ANO("1a", "Último ano"),
    TODOS("todos", "Todo o histórico");

    private final String codigo;
    private final String descricao;

    PeriodoHistorico(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Vazio significa "sem limite de data". */
    public Optional<LocalDateTime> dataDeCorte(LocalDateTime agora) {
        return switch (this) {
            case UM_MES -> Optional.of(agora.minusMonths(1));
            case TRES_MESES -> Optional.of(agora.minusMonths(3));
            case SEIS_MESES -> Optional.of(agora.minusMonths(6));
            case UM_ANO -> Optional.of(agora.minusYears(1));
            case TODOS -> Optional.empty();
        };
    }

    /** Valor ausente equivale a "todos"; valor desconhecido é erro de negócio. */
    public static PeriodoHistorico deCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return TODOS;
        }
        for (PeriodoHistorico periodo : values()) {
            if (periodo.codigo.equalsIgnoreCase(codigo.trim())) {
                return periodo;
            }
        }
        throw new RegraDeNegocioException("Período inválido. Valores aceitos: 1m, 3m, 6m, 1a ou todos.");
    }
}
