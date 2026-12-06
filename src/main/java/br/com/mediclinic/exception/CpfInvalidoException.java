package br.com.mediclinic.exception;

public class CpfInvalidoException extends RegraDeNegocioException {

    public CpfInvalidoException() {
        super("CPF inválido. Confira os 11 dígitos.");
    }
}
