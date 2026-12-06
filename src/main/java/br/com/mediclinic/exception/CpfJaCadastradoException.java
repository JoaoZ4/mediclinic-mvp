package br.com.mediclinic.exception;

public class CpfJaCadastradoException extends RegraDeNegocioException {

    public CpfJaCadastradoException() {
        super("Já existe um paciente cadastrado com este CPF.");
    }
}
