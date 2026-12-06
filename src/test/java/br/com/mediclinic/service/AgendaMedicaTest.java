package br.com.mediclinic.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AgendaMedicaTest {

    private final AgendaMedica agenda = new AgendaMedica();

    @Test
    @DisplayName("Dia útil tem 7 horários: 08h-11h e 14h-16h")
    void diaUtilTemSeteHorarios() {
        LocalDate quarta = LocalDate.of(2026, 12, 9);

        assertThat(agenda.horariosDoDia(quarta)).containsExactly(
                quarta.atTime(8, 0), quarta.atTime(9, 0), quarta.atTime(10, 0), quarta.atTime(11, 0),
                quarta.atTime(14, 0), quarta.atTime(15, 0), quarta.atTime(16, 0));
    }

    @Test
    @DisplayName("Sábado e domingo não têm atendimento")
    void fimDeSemanaNaoTemHorarios() {
        assertThat(agenda.horariosDoDia(LocalDate.of(2026, 12, 12))).isEmpty();
        assertThat(agenda.horariosDoDia(LocalDate.of(2026, 12, 13))).isEmpty();
    }

    @Test
    @DisplayName("Só aceita horários exatos da grade")
    void reconheceHorarioDeAtendimento() {
        assertThat(agenda.ehHorarioDeAtendimento(LocalDateTime.of(2026, 12, 10, 10, 0))).isTrue();
        assertThat(agenda.ehHorarioDeAtendimento(LocalDateTime.of(2026, 12, 10, 12, 0))).isFalse();
        assertThat(agenda.ehHorarioDeAtendimento(LocalDateTime.of(2026, 12, 10, 10, 30))).isFalse();
        assertThat(agenda.ehHorarioDeAtendimento(LocalDateTime.of(2026, 12, 12, 10, 0))).isFalse();
    }
}
