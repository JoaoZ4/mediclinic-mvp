package br.com.mediclinic.util;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidator implements ConstraintValidator<CpfValido, String> {

    /** Vazio é tratado por @NotBlank; aqui só se valida o conteúdo informado. */
    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        return valor == null || valor.isBlank() || CpfUtil.valido(valor);
    }
}
