package br.com.mediclinic.service;

/**
 * Contrato de envio de notificações. O MVP usa uma implementação simulada;
 * trocar por e-mail/SMS real é só criar outra implementação (princípio da inversão de dependência).
 */
public interface EnviadorDeNotificacao {

    void enviar(String canal, String destinatario, String assunto, String mensagem);
}
