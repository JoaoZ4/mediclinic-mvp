package br.com.mediclinic.dto;

import java.time.LocalDateTime;

/** Linha do histórico: o que a tela precisa, sem expor as entidades. */
public record HistoricoConsultaDTO(
        Long consultaId,
        LocalDateTime dataConsulta,
        String nomeMedico,
        String crmMedico,
        String especialidade,
        boolean possuiReceita,
        String urlDownloadPdf
) {
}
