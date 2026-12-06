package br.com.mediclinic.event;

import br.com.mediclinic.service.EnviadorDeNotificacao;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.format.DateTimeFormatter;

/**
 * Observador do agendamento: só envia a confirmação depois que a consulta foi
 * gravada com sucesso (AFTER_COMMIT), então um agendamento que falha não notifica ninguém.
 */
@Component
public class NotificacaoListener {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final EnviadorDeNotificacao enviador;

    public NotificacaoListener(EnviadorDeNotificacao enviador) {
        this.enviador = enviador;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void aoAgendarConsulta(ConsultaAgendadaEvent evento) {
        boolean temEmail = evento.pacienteEmail() != null && !evento.pacienteEmail().isBlank();
        String canal = temEmail ? "E-MAIL" : "SMS";
        String destinatario = temEmail ? evento.pacienteEmail() : evento.pacienteTelefone();

        String assunto = "Consulta agendada - " + DATA_HORA.format(evento.dataHora());
        String mensagem = String.format(
                "Olá, %s! Sua consulta de %s com %s está confirmada para %s. "
                        + "Chegue com 15 minutos de antecedência.",
                evento.pacienteNome(), evento.especialidade(), evento.medicoNome(),
                DATA_HORA.format(evento.dataHora()));

        enviador.enviar(canal, destinatario, assunto, mensagem);
    }
}
