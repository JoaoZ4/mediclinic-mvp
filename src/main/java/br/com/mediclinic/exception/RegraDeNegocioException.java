package br.com.mediclinic.exception;

/** Violação de uma regra de negócio (dados válidos no formato, mas inaceitáveis para o sistema). */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
