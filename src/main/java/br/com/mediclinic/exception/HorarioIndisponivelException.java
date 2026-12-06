package br.com.mediclinic.exception;

public class HorarioIndisponivelException extends RegraDeNegocioException {

    public HorarioIndisponivelException() {
        super("Este horário acabou de ser ocupado. Escolha outro horário disponível.");
    }
}
