package br.com.mediclinic.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CpfValidatorTest {

    private final CpfValidator validador = new CpfValidator();

    @Test
    @DisplayName("Vazio e nulo passam: a obrigatoriedade é checada por @NotBlank")
    void deveDeixarVazioParaOutraRegra() {
        assertThat(validador.isValid(null, null)).isTrue();
        assertThat(validador.isValid("   ", null)).isTrue();
    }

    @Test
    @DisplayName("Valida o conteúdo quando informado")
    void deveValidarConteudoInformado() {
        assertThat(validador.isValid("529.982.247-25", null)).isTrue();
        assertThat(validador.isValid("529.982.247-26", null)).isFalse();
    }
}
