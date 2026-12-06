package br.com.mediclinic.service;

import br.com.mediclinic.event.ConsultaAgendadaEvent;
import br.com.mediclinic.exception.CpfInvalidoException;
import br.com.mediclinic.exception.HorarioIndisponivelException;
import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.exception.RegraDeNegocioException;
import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.model.StatusConsulta;
import br.com.mediclinic.repository.ConsultaRepository;
import br.com.mediclinic.repository.ConvenioRepository;
import br.com.mediclinic.repository.EspecialidadeRepository;
import br.com.mediclinic.repository.MedicoRepository;
import br.com.mediclinic.repository.PacienteRepository;
import br.com.mediclinic.support.ObjetosDeTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    /** Quarta-feira, 09/12/2026, 09:30 em Brasília. */
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-09T12:30:00Z"), ZONA);
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 9);
    /** Quinta-feira, 10h: dentro da grade, no futuro e dentro da janela. */
    private static final LocalDateTime HORARIO_VALIDO = LocalDateTime.of(2026, 12, 10, 10, 0);

    @Mock
    private MedicoRepository medicoRepository;
    @Mock
    private PacienteRepository pacienteRepository;
    @Mock
    private ConsultaRepository consultaRepository;
    @Mock
    private EspecialidadeRepository especialidadeRepository;
    @Mock
    private ConvenioRepository convenioRepository;
    @Mock
    private ApplicationEventPublisher publicador;

    private AgendamentoService service;

    @BeforeEach
    void criarServico() {
        service = criarServico(RELOGIO);
    }

    private AgendamentoService criarServico(Clock relogio) {
        return new AgendamentoService(medicoRepository, pacienteRepository, consultaRepository,
                especialidadeRepository, convenioRepository, new AgendaMedica(), publicador, relogio);
    }

    // ---------- horários livres ----------

    @Test
    @DisplayName("Hoje: remove os horários que já passaram e os já ocupados pela agenda do médico")
    void horariosLivresHojeRemovePassadosEOcupados() {
        when(medicoRepository.existsById(1L)).thenReturn(true);
        when(consultaRepository.buscarHorariosOcupados(1L, HOJE.atStartOfDay(), HOJE.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(HOJE.atTime(11, 0)));

        List<LocalDateTime> livres = service.horariosLivres(1L, HOJE);

        // são 09:30: 08h e 09h já passaram; 11h está ocupado
        assertThat(livres).containsExactly(
                HOJE.atTime(10, 0), HOJE.atTime(14, 0), HOJE.atTime(15, 0), HOJE.atTime(16, 0));
    }

    @Test
    @DisplayName("Dia futuro sem consultas: todos os 7 horários ficam livres")
    void horariosLivresDiaFuturoVazio() {
        when(medicoRepository.existsById(1L)).thenReturn(true);

        assertThat(service.horariosLivres(1L, LocalDate.of(2026, 12, 10))).hasSize(7);
    }

    @Test
    @DisplayName("Fim de semana: nenhum horário")
    void horariosLivresFimDeSemana() {
        when(medicoRepository.existsById(1L)).thenReturn(true);

        assertThat(service.horariosLivres(1L, LocalDate.of(2026, 12, 12))).isEmpty();
    }

    @Test
    @DisplayName("Rejeita data no passado")
    void horariosLivresDataNoPassado() {
        assertThatThrownBy(() -> service.horariosLivres(1L, HOJE.minusDays(1)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("23/12/2026");
    }

    @Test
    @DisplayName("Rejeita data além da janela de 14 dias")
    void horariosLivresAlemDaJanela() {
        assertThatThrownBy(() -> service.horariosLivres(1L, HOJE.plusDays(15)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("Médico inexistente é 'não encontrado'")
    void horariosLivresMedicoInexistente() {
        when(medicoRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.horariosLivres(99L, HOJE))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("Primeira data disponível pula o fim de semana quando o dia de hoje já acabou")
    void primeiraDataDisponivelPulaFimDeSemana() {
        // sexta-feira, 18:00: acabou o expediente; sábado e domingo não atendem; segunda é a primeira livre
        Clock sextaNoite = Clock.fixed(Instant.parse("2026-12-11T21:00:00Z"), ZONA);
        when(medicoRepository.existsById(1L)).thenReturn(true);

        Optional<LocalDate> data = criarServico(sextaNoite).primeiraDataDisponivel(1L);

        assertThat(data).contains(LocalDate.of(2026, 12, 14));
    }

    // ---------- agendar ----------

    @Test
    @DisplayName("Agenda a consulta, grava como AGENDADA e publica o evento para o envio da confirmação")
    void deveAgendarEPublicarEvento() {
        Paciente paciente = ObjetosDeTeste.paciente(7L, "Maria Silva", ObjetosDeTeste.CPF_VALIDO,
                "maria@example.com", "(34) 99999-1111");
        Medico medico = ObjetosDeTeste.medico(1L, "Dra. Helena Ribeiro", "CRM/SP 334455",
                ObjetosDeTeste.especialidade("Cardiologia"));
        when(pacienteRepository.findByCpf("52998224725")).thenReturn(Optional.of(paciente));
        when(medicoRepository.buscarCompletoPorId(1L)).thenReturn(Optional.of(medico));
        when(consultaRepository.saveAndFlush(any(Consulta.class))).thenAnswer(inv -> {
            Consulta consulta = inv.getArgument(0);
            ReflectionTestUtils.setField(consulta, "id", 100L);
            return consulta;
        });

        Consulta consulta = service.agendar("529.982.247-25", 1L, HORARIO_VALIDO);

        assertThat(consulta.getId()).isEqualTo(100L);
        assertThat(consulta.getStatus()).isEqualTo(StatusConsulta.AGENDADA);
        assertThat(consulta.getDataHora()).isEqualTo(HORARIO_VALIDO);
        verify(consultaRepository).existsByMedicoIdAndDataHora(1L, HORARIO_VALIDO);

        ArgumentCaptor<ConsultaAgendadaEvent> captor = ArgumentCaptor.forClass(ConsultaAgendadaEvent.class);
        verify(publicador).publishEvent(captor.capture());
        ConsultaAgendadaEvent evento = captor.getValue();
        assertThat(evento.consultaId()).isEqualTo(100L);
        assertThat(evento.pacienteNome()).isEqualTo("Maria Silva");
        assertThat(evento.pacienteEmail()).isEqualTo("maria@example.com");
        assertThat(evento.medicoNome()).isEqualTo("Dra. Helena Ribeiro");
        assertThat(evento.especialidade()).isEqualTo("Cardiologia");
        assertThat(evento.dataHora()).isEqualTo(HORARIO_VALIDO);
    }

    @Test
    @DisplayName("Horário já ocupado: erro amigável, nada é gravado e ninguém é notificado")
    void deveRecusarHorarioOcupado() {
        Paciente paciente = ObjetosDeTeste.paciente(7L, "Maria Silva", ObjetosDeTeste.CPF_VALIDO, null, "(34) 99999-1111");
        Medico medico = ObjetosDeTeste.medico(1L, "Dr. Rafael", "CRM/SP 1", ObjetosDeTeste.especialidade("Clínica Geral"));
        when(pacienteRepository.findByCpf("52998224725")).thenReturn(Optional.of(paciente));
        when(medicoRepository.buscarCompletoPorId(1L)).thenReturn(Optional.of(medico));
        when(consultaRepository.existsByMedicoIdAndDataHora(1L, HORARIO_VALIDO)).thenReturn(true);

        assertThatThrownBy(() -> service.agendar(ObjetosDeTeste.CPF_VALIDO, 1L, HORARIO_VALIDO))
                .isInstanceOf(HorarioIndisponivelException.class);

        verify(consultaRepository, never()).saveAndFlush(any());
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("Corrida no banco: se a restrição única disparar, vira 'horário indisponível'")
    void deveTraduzirViolacaoDeUnicidadeDoHorario() {
        Paciente paciente = ObjetosDeTeste.paciente(7L, "Maria Silva", ObjetosDeTeste.CPF_VALIDO, null, "(34) 99999-1111");
        Medico medico = ObjetosDeTeste.medico(1L, "Dr. Rafael", "CRM/SP 1", ObjetosDeTeste.especialidade("Clínica Geral"));
        when(pacienteRepository.findByCpf("52998224725")).thenReturn(Optional.of(paciente));
        when(medicoRepository.buscarCompletoPorId(1L)).thenReturn(Optional.of(medico));
        when(consultaRepository.saveAndFlush(any(Consulta.class)))
                .thenThrow(new DataIntegrityViolationException("uk_consulta_medico_horario"));

        assertThatThrownBy(() -> service.agendar(ObjetosDeTeste.CPF_VALIDO, 1L, HORARIO_VALIDO))
                .isInstanceOf(HorarioIndisponivelException.class);

        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("CPF inválido é recusado antes de qualquer consulta ao banco")
    void deveRecusarCpfInvalido() {
        assertThatThrownBy(() -> service.agendar("123", 1L, HORARIO_VALIDO))
                .isInstanceOf(CpfInvalidoException.class);

        verifyNoInteractions(pacienteRepository, medicoRepository, consultaRepository, publicador);
    }

    @Test
    @DisplayName("Paciente não cadastrado: orienta a fazer o cadastro")
    void deveRecusarPacienteNaoCadastrado() {
        when(pacienteRepository.findByCpf("52998224725")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.agendar(ObjetosDeTeste.CPF_VALIDO, 1L, HORARIO_VALIDO))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("cadastro");

        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("Não agenda em horário que já passou")
    void deveRecusarHorarioNoPassado() {
        assertThatThrownBy(() -> service.agendar(ObjetosDeTeste.CPF_VALIDO, 1L, HOJE.atTime(8, 0)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("passou");
    }

    @Test
    @DisplayName("Não agenda fora da grade (12h), em fim de semana ou com minutos quebrados")
    void deveRecusarHorarioForaDaGrade() {
        for (LocalDateTime invalido : List.of(
                LocalDateTime.of(2026, 12, 10, 12, 0),
                LocalDateTime.of(2026, 12, 12, 10, 0),
                LocalDateTime.of(2026, 12, 10, 10, 30))) {
            assertThatThrownBy(() -> service.agendar(ObjetosDeTeste.CPF_VALIDO, 1L, invalido))
                    .as("horário %s", invalido)
                    .isInstanceOf(RegraDeNegocioException.class)
                    .hasMessageContaining("fora da agenda");
        }
    }

    @Test
    @DisplayName("Não agenda além da janela de 14 dias")
    void deveRecusarAlemDaJanela() {
        assertThatThrownBy(() -> service.agendar(ObjetosDeTeste.CPF_VALIDO, 1L, LocalDateTime.of(2026, 12, 24, 10, 0)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("até");
    }

    @Test
    @DisplayName("Exige que um horário seja escolhido")
    void deveExigirHorario() {
        assertThatThrownBy(() -> service.agendar(ObjetosDeTeste.CPF_VALIDO, 1L, null))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Escolha um horário");
    }
}
