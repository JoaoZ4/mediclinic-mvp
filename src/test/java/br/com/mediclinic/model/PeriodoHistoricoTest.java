package br.com.mediclinic.model;

import br.com.mediclinic.exception.RegraDeNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodoHistoricoTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 10, 12, 0);

    @ParameterizedTest
    @CsvSource({
            "1m, 2026-11-10T12:00",
            "3m, 2026-09-10T12:00",
            "6m, 2026-06-10T12:00",
            "1a, 2025-12-10T12:00"
    })
    @DisplayName("Calcula a data de corte de cada período a partir de 'agora'")
    void deveCalcularDataDeCorte(String codigo, LocalDateTime esperado) {
        assertThat(PeriodoHistorico.deCodigo(codigo).dataDeCorte(AGORA)).contains(esperado);
    }

    @Test
    @DisplayName("'todos' não limita a data")
    void todosNaoTemDataDeCorte() {
        assertThat(PeriodoHistorico.deCodigo("todos").dataDeCorte(AGORA)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    @DisplayName("Código em branco equivale a 'todos'")
    void codigoEmBrancoViraTodos(String codigo) {
        assertThat(PeriodoHistorico.deCodigo(codigo)).isEqualTo(PeriodoHistorico.TODOS);
    }

    @Test
    @DisplayName("Código nulo equivale a 'todos' e maiúsculas/minúsculas não importam")
    void codigoNuloEIgnoraCaixa() {
        assertThat(PeriodoHistorico.deCodigo(null)).isEqualTo(PeriodoHistorico.TODOS);
        assertThat(PeriodoHistorico.deCodigo("1M")).isEqualTo(PeriodoHistorico.UM_MES);
        assertThat(PeriodoHistorico.deCodigo("TODOS")).isEqualTo(PeriodoHistorico.TODOS);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2m", "abc", "10a", "-1m"})
    @DisplayName("Código desconhecido é erro de negócio com a lista de valores aceitos")
    void deveRejeitarCodigoInvalido(String codigo) {
        assertThatThrownBy(() -> PeriodoHistorico.deCodigo(codigo))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("1m, 3m, 6m, 1a ou todos");
    }
}
