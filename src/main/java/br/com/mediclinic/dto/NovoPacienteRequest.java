package br.com.mediclinic.dto;

import java.time.LocalDate;

/** Dados de entrada do serviço de cadastro (independente da tela e das anotações de formulário). */
public record NovoPacienteRequest(
        String nome,
        String cpf,
        LocalDate dataNascimento,
        String telefone,
        String email,
        Long convenioId
) {
}
