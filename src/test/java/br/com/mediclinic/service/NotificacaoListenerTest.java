package br.com.mediclinic.service;

import br.com.mediclinic.event.ConsultaAgendadaEvent;
import br.com.mediclinic.event.NotificacaoListener;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificacaoListenerTest {

    private static final LocalDateTime HORARIO = LocalDateTime.of(2026, 12, 10, 10, 0);

    @Mock
    private EnviadorDeNotificacao enviador;

    @InjectMocks
    private NotificacaoListener listener;

    @Test
    @DisplayName("Paciente com e-mail recebe a confirmação por e-mail")
    void deveEnviarPorEmailQuandoHaEmail() {
        listener.aoAgendarConsulta(new ConsultaAgendadaEvent(1L, "Maria Silva", "maria@example.com",
                "(34) 99999-1111", "Dra. Helena Ribeiro", "Cardiologia", HORARIO));

        verify(enviador).enviar(
                eq("E-MAIL"),
                eq("maria@example.com"),
                eq("Consulta agendada - 10/12/2026 às 10:00"),
                contains("Dra. Helena Ribeiro"));
    }

    @Test
    @DisplayName("Paciente sem e-mail recebe a confirmação por SMS, no telefone")
    void deveEnviarPorSmsQuandoNaoHaEmail() {
        listener.aoAgendarConsulta(new ConsultaAgendadaEvent(2L, "João Souza", " ",
                "(34) 98888-2222", "Dr. Rafael Moreira", "Clínica Geral", HORARIO));

        verify(enviador).enviar(
                eq("SMS"),
                eq("(34) 98888-2222"),
                eq("Consulta agendada - 10/12/2026 às 10:00"),
                contains("João Souza"));
    }
}
