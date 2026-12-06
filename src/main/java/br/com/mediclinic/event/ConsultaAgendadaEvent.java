package br.com.mediclinic.event;

import java.time.LocalDateTime;

/**
 * Evento de domínio publicado quando uma consulta é agendada (padrão Observer).
 * Leva todos os dados que os ouvintes precisam, para que eles não dependam do banco.
 */
public record ConsultaAgendadaEvent(
        Long consultaId,
        String pacienteNome,
        String pacienteEmail,
        String pacienteTelefone,
        String medicoNome,
        String especialidade,
        LocalDateTime dataHora
) {
}
