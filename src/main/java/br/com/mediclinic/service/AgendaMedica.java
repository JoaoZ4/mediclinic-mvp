package br.com.mediclinic.service;

import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Política de atendimento do MVP: segunda a sexta, consultas de 1 hora,
 * das 08h às 12h e das 14h às 17h. Isolada em uma classe para ser trocada/evoluída
 * (por exemplo, agenda individual por médico) sem mexer no serviço de agendamento.
 */
@Component
public class AgendaMedica {

    private static final List<LocalTime> HORARIOS = List.of(
            LocalTime.of(8, 0), LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(11, 0),
            LocalTime.of(14, 0), LocalTime.of(15, 0), LocalTime.of(16, 0));

    /** Todos os horários de atendimento do dia (vazio em fim de semana). */
    public List<LocalDateTime> horariosDoDia(LocalDate dia) {
        if (dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return List.of();
        }
        return HORARIOS.stream().map(dia::atTime).toList();
    }

    public boolean ehHorarioDeAtendimento(LocalDateTime dataHora) {
        return horariosDoDia(dataHora.toLocalDate()).contains(dataHora);
    }
}
