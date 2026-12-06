package br.com.mediclinic.service;

import br.com.mediclinic.event.ConsultaAgendadaEvent;
import br.com.mediclinic.exception.CpfInvalidoException;
import br.com.mediclinic.exception.HorarioIndisponivelException;
import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.exception.RegraDeNegocioException;
import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Convenio;
import br.com.mediclinic.model.Especialidade;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.model.StatusConsulta;
import br.com.mediclinic.repository.ConsultaRepository;
import br.com.mediclinic.repository.ConvenioRepository;
import br.com.mediclinic.repository.EspecialidadeRepository;
import br.com.mediclinic.repository.MedicoRepository;
import br.com.mediclinic.repository.PacienteRepository;
import br.com.mediclinic.util.CpfUtil;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class AgendamentoService {

    /** Quantos dias à frente o paciente pode marcar. */
    public static final int JANELA_EM_DIAS = 14;

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MedicoRepository medicoRepository;
    private final PacienteRepository pacienteRepository;
    private final ConsultaRepository consultaRepository;
    private final EspecialidadeRepository especialidadeRepository;
    private final ConvenioRepository convenioRepository;
    private final AgendaMedica agenda;
    private final ApplicationEventPublisher publicador;
    private final Clock clock;

    public AgendamentoService(MedicoRepository medicoRepository,
                              PacienteRepository pacienteRepository,
                              ConsultaRepository consultaRepository,
                              EspecialidadeRepository especialidadeRepository,
                              ConvenioRepository convenioRepository,
                              AgendaMedica agenda,
                              ApplicationEventPublisher publicador,
                              Clock clock) {
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.consultaRepository = consultaRepository;
        this.especialidadeRepository = especialidadeRepository;
        this.convenioRepository = convenioRepository;
        this.agenda = agenda;
        this.publicador = publicador;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Especialidade> listarEspecialidades() {
        return especialidadeRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public List<Convenio> listarConvenios() {
        return convenioRepository.findAllByOrderByNomeAsc();
    }

    /** Médicos filtrados por especialidade e/ou convênio aceito (filtro nulo = qualquer). */
    @Transactional(readOnly = true)
    public List<Medico> buscarMedicos(Long especialidadeId, Long convenioId) {
        return medicoRepository.buscarPorFiltros(especialidadeId, convenioId);
    }

    @Transactional(readOnly = true)
    public Medico buscarMedico(Long medicoId) {
        return medicoRepository.buscarCompletoPorId(medicoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Médico não encontrado."));
    }

    @Transactional(readOnly = true)
    public Consulta buscarConsulta(Long consultaId) {
        return consultaRepository.buscarCompletaPorId(consultaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta não encontrada."));
    }

    public LocalDate dataMinima() {
        return LocalDate.now(clock);
    }

    public LocalDate dataMaxima() {
        return LocalDate.now(clock).plusDays(JANELA_EM_DIAS);
    }

    /** Horários do dia que ainda não passaram e não estão ocupados na agenda do médico. */
    @Transactional(readOnly = true)
    public List<LocalDateTime> horariosLivres(Long medicoId, LocalDate data) {
        if (data.isBefore(dataMinima()) || data.isAfter(dataMaxima())) {
            throw new RegraDeNegocioException("Escolha uma data entre hoje e " + DATA.format(dataMaxima()) + ".");
        }
        if (!medicoRepository.existsById(medicoId)) {
            throw new RecursoNaoEncontradoException("Médico não encontrado.");
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        Set<LocalDateTime> ocupados = new HashSet<>(consultaRepository.buscarHorariosOcupados(
                medicoId, data.atStartOfDay(), data.plusDays(1).atStartOfDay()));

        return agenda.horariosDoDia(data).stream()
                .filter(horario -> horario.isAfter(agora))
                .filter(horario -> !ocupados.contains(horario))
                .toList();
    }

    /** Primeiro dia da janela de agendamento que ainda tem horário livre. */
    @Transactional(readOnly = true)
    public Optional<LocalDate> primeiraDataDisponivel(Long medicoId) {
        for (int dia = 0; dia <= JANELA_EM_DIAS; dia++) {
            LocalDate data = dataMinima().plusDays(dia);
            if (!horariosLivres(medicoId, data).isEmpty()) {
                return Optional.of(data);
            }
        }
        return Optional.empty();
    }

    @Transactional
    public Consulta agendar(String cpfInformado, Long medicoId, LocalDateTime dataHora) {
        String cpf = CpfUtil.normalizar(cpfInformado);
        if (!CpfUtil.valido(cpf)) {
            throw new CpfInvalidoException();
        }
        validarHorario(dataHora);

        Paciente paciente = pacienteRepository.findByCpf(cpf)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Paciente não cadastrado. Faça o cadastro antes de agendar."));
        Medico medico = buscarMedico(medicoId);

        if (consultaRepository.existsByMedicoIdAndDataHora(medicoId, dataHora)) {
            throw new HorarioIndisponivelException();
        }

        Consulta consulta;
        try {
            consulta = consultaRepository.saveAndFlush(
                    new Consulta(paciente, medico, dataHora, StatusConsulta.AGENDADA));
        } catch (DataIntegrityViolationException e) {
            // outro paciente pegou o mesmo horário entre a checagem e a gravação
            throw new HorarioIndisponivelException();
        }

        publicador.publishEvent(new ConsultaAgendadaEvent(
                consulta.getId(),
                paciente.getNome(),
                paciente.getEmail(),
                paciente.getTelefone(),
                medico.getNome(),
                medico.getEspecialidade().getNome(),
                dataHora));
        return consulta;
    }

    private void validarHorario(LocalDateTime dataHora) {
        if (dataHora == null) {
            throw new RegraDeNegocioException("Escolha um horário disponível.");
        }
        LocalDateTime agora = LocalDateTime.now(clock);
        if (!dataHora.isAfter(agora)) {
            throw new RegraDeNegocioException("Não é possível agendar em um horário que já passou.");
        }
        if (dataHora.toLocalDate().isAfter(dataMaxima())) {
            throw new RegraDeNegocioException("Só é possível agendar até " + DATA.format(dataMaxima()) + ".");
        }
        if (!agenda.ehHorarioDeAtendimento(dataHora)) {
            throw new RegraDeNegocioException("Horário fora da agenda de atendimento do médico.");
        }
    }
}
