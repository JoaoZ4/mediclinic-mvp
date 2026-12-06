package br.com.mediclinic.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CpfUtilTest {

    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "529.982.247-25", "111.444.777-35", "390.533.447-05", " 529 982 247 25 "})
    @DisplayName("Aceita CPFs válidos, com ou sem pontuação")
    void deveAceitarCpfValido(String cpf) {
        assertThat(CpfUtil.valido(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224726", "111.111.111-11", "00000000000", "123", "abcdefghijk", "5299822472555", ""})
    @DisplayName("Rejeita dígito verificador errado, sequência repetida, tamanho errado e texto sem dígitos")
    void deveRejeitarCpfInvalido(String cpf) {
        assertThat(CpfUtil.valido(cpf)).isFalse();
    }

    @Test
    @DisplayName("Rejeita CPF nulo")
    void deveRejeitarNulo() {
        assertThat(CpfUtil.valido(null)).isFalse();
    }

    @Test
    @DisplayName("Normaliza removendo tudo que não é dígito")
    void deveNormalizar() {
        assertThat(CpfUtil.normalizar("529.982.247-25")).isEqualTo("52998224725");
        assertThat(CpfUtil.normalizar(null)).isEmpty();
    }

    @Test
    @DisplayName("Formata no padrão 000.000.000-00 e devolve o valor original se não tiver 11 dígitos")
    void deveFormatar() {
        assertThat(CpfUtil.formatar("52998224725")).isEqualTo("529.982.247-25");
        assertThat(CpfUtil.formatar("123")).isEqualTo("123");
        assertThat(CpfUtil.formatar(null)).isEmpty();
    }
}
