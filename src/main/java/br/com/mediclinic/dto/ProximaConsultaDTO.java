package br.com.mediclinic.dto;

import java.time.LocalDateTime;

public record ProximaConsultaDTO(
        Long consultaId,
        LocalDateTime dataConsulta,
        String nomeMedico,
        String especialidade
) {
}
