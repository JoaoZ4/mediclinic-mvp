package br.com.mediclinic.service;

import br.com.mediclinic.model.Notificacao;
import br.com.mediclinic.repository.NotificacaoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/** Não envia nada de verdade: registra no log e guarda no banco (aparece em /notificacoes). */
@Component
public class EnviadorSimulado implements EnviadorDeNotificacao {

    private static final Logger LOG = LoggerFactory.getLogger(EnviadorSimulado.class);

    private final NotificacaoRepository notificacaoRepository;
    private final Clock clock;

    public EnviadorSimulado(NotificacaoRepository notificacaoRepository, Clock clock) {
        this.notificacaoRepository = notificacaoRepository;
        this.clock = clock;
    }

    @Override
    public void enviar(String canal, String destinatario, String assunto, String mensagem) {
        LOG.info("[{}] para {} | {}", canal, destinatario, assunto);
        notificacaoRepository.save(new Notificacao(canal, destinatario, assunto, mensagem, LocalDateTime.now(clock)));
    }
}
