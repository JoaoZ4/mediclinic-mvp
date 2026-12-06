package br.com.mediclinic.service;

import br.com.mediclinic.dto.HistoricoConsultaDTO;
import br.com.mediclinic.dto.ProximaConsultaDTO;
import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.exception.RegraDeNegocioException;
import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.model.Receita;
import br.com.mediclinic.model.StatusConsulta;
import br.com.mediclinic.repository.ConsultaRepository;
import br.com.mediclinic.repository.ReceitaRepository;
import br.com.mediclinic.support.ObjetosDeTeste;
import br.com.mediclinic.util.PdfReceitaGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoricoServiceTest {

    /** "Agora" fixo: 10/12/2026 às 12:00. */
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC);
    private static final Long PACIENTE_ID = 1L;

    @Mock
    private ConsultaRepository consultaRepository;
    @Mock
    private ReceitaRepository receitaRepository;
    @Mock
    private PdfReceitaGenerator pdfGenerator;

    private HistoricoService service;
    private Paciente paciente;
    private Medico medico;

    @BeforeEach
    void preparar() {
        service = new HistoricoService(consultaRepository, receitaRepository, pdfGenerator, RELOGIO);
        paciente = ObjetosDeTeste.paciente(PACIENTE_ID, "Maria Silva", ObjetosDeTeste.CPF_VALIDO, null, "(34) 99999-1111");
        medico = ObjetosDeTeste.medico(5L, "Dra. Helena Ribeiro", "CRM/SP 334455", ObjetosDeTeste.especialidade("Cardiologia"));
    }

    private Consulta consultaFinalizada(Long id, LocalDateTime dataHora) {
        return ObjetosDeTeste.consulta(id, paciente, medico, dataHora, StatusConsulta.FINALIZADA);
    }

    @Test
    @DisplayName("Mapeia consulta com receita para o DTO, incluindo a URL de download do PDF")
    void deveMapearConsultaComReceita() {
        Consulta consulta = consultaFinalizada(10L, LocalDateTime.of(2026, 11, 28, 9, 0));
        ObjetosDeTeste.receita(20L, consulta, "Losartana 50 mg", LocalDateTime.of(2026, 11, 28, 9, 40));
        when(consultaRepository.buscarPorPacienteEStatus(PACIENTE_ID, StatusConsulta.FINALIZADA, LocalDateTime.of(2026, 6, 10, 12, 0)))
                .thenReturn(List.of(consulta));

        List<HistoricoConsultaDTO> historico = service.obterHistoricoConsultas(PACIENTE_ID, "6m");

        assertThat(historico).singleElement().satisfies(dto -> {
            assertThat(dto.consultaId()).isEqualTo(10L);
            assertThat(dto.dataConsulta()).isEqualTo(LocalDateTime.of(2026, 11, 28, 9, 0));
            assertThat(dto.nomeMedico()).isEqualTo("Dra. Helena Ribeiro");
            assertThat(dto.crmMedico()).isEqualTo("CRM/SP 334455");
            assertThat(dto.especialidade()).isEqualTo("Cardiologia");
            assertThat(dto.possuiReceita()).isTrue();
            assertThat(dto.urlDownloadPdf()).isEqualTo("/pacientes/1/consultas/10/receita/pdf");
        });
    }

    @Test
    @DisplayName("Consulta sem receita não gera URL de download")
    void deveMarcarSemReceita() {
        Consulta consulta = consultaFinalizada(11L, LocalDateTime.of(2026, 10, 1, 8, 0));
        when(consultaRepository.buscarPorPacienteEStatus(PACIENTE_ID, StatusConsulta.FINALIZADA, null))
                .thenReturn(List.of(consulta));

        List<HistoricoConsultaDTO> historico = service.obterHistoricoConsultas(PACIENTE_ID, "todos");

        assertThat(historico).singleElement().satisfies(dto -> {
            assertThat(dto.possuiReceita()).isFalse();
            assertThat(dto.urlDownloadPdf()).isNull();
        });
    }

    @ParameterizedTest
    @CsvSource({
            "1m, 2026-11-10T12:00",
            "3m, 2026-09-10T12:00",
            "6m, 2026-06-10T12:00",
            "1a, 2025-12-10T12:00"
    })
    @DisplayName("Filtra pelo período: a data de corte enviada ao repositório é calculada a partir de 'agora'")
    void deveCalcularDataDeCortePeloPeriodo(String periodo, LocalDateTime esperado) {
        service.obterHistoricoConsultas(PACIENTE_ID, periodo);

        verify(consultaRepository).buscarPorPacienteEStatus(PACIENTE_ID, StatusConsulta.FINALIZADA, esperado);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"todos", "TODOS"})
    @DisplayName("'todos' (ou período ausente) não filtra por data")
    void naoDeveFiltrarPorDataQuandoPeriodoForTodos(String periodo) {
        service.obterHistoricoConsultas(PACIENTE_ID, periodo);

        verify(consultaRepository).buscarPorPacienteEStatus(PACIENTE_ID, StatusConsulta.FINALIZADA, null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2m", "abc", "10a"})
    @DisplayName("Período inválido: erro de negócio e nenhuma consulta ao banco")
    void deveLancarExcecaoQuandoPeriodoForInvalido(String periodoInvalido) {
        assertThatThrownBy(() -> service.obterHistoricoConsultas(PACIENTE_ID, periodoInvalido))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Período inválido");

        verifyNoInteractions(consultaRepository);
    }

    @Test
    @DisplayName("Paciente sem consultas finalizadas recebe lista vazia")
    void deveRetornarListaVazia() {
        when(consultaRepository.buscarPorPacienteEStatus(PACIENTE_ID, StatusConsulta.FINALIZADA, null))
                .thenReturn(List.of());

        assertThat(service.obterHistoricoConsultas(PACIENTE_ID, "todos")).isEmpty();
    }

    @Test
    @DisplayName("Mantém a ordem do repositório (mais recente primeiro)")
    void deveManterOrdemDoRepositorio() {
        Consulta recente = consultaFinalizada(2L, LocalDateTime.of(2026, 12, 1, 10, 0));
        Consulta antiga = consultaFinalizada(1L, LocalDateTime.of(2026, 8, 1, 10, 0));
        when(consultaRepository.buscarPorPacienteEStatus(PACIENTE_ID, StatusConsulta.FINALIZADA, null))
                .thenReturn(List.of(recente, antiga));

        List<HistoricoConsultaDTO> historico = service.obterHistoricoConsultas(PACIENTE_ID, "todos");

        assertThat(historico).extracting(HistoricoConsultaDTO::consultaId).containsExactly(2L, 1L);
    }

    @Test
    @DisplayName("Lista as próximas consultas agendadas a partir de agora")
    void deveListarProximasConsultas() {
        Consulta futura = ObjetosDeTeste.consulta(30L, paciente, medico,
                LocalDateTime.of(2026, 12, 15, 14, 0), StatusConsulta.AGENDADA);
        when(consultaRepository.buscarProximas(PACIENTE_ID, StatusConsulta.AGENDADA, LocalDateTime.of(2026, 12, 10, 12, 0)))
                .thenReturn(List.of(futura));

        List<ProximaConsultaDTO> proximas = service.listarProximasConsultas(PACIENTE_ID);

        assertThat(proximas).singleElement().satisfies(dto -> {
            assertThat(dto.consultaId()).isEqualTo(30L);
            assertThat(dto.nomeMedico()).isEqualTo("Dra. Helena Ribeiro");
            assertThat(dto.especialidade()).isEqualTo("Cardiologia");
        });
    }

    @Test
    @DisplayName("Devolve os bytes do PDF quando a receita da consulta existe")
    void deveGerarPdfQuandoReceitaExiste() {
        Consulta consulta = consultaFinalizada(10L, LocalDateTime.of(2026, 11, 28, 9, 0));
        Receita receita = ObjetosDeTeste.receita(20L, consulta, "Losartana 50 mg", LocalDateTime.of(2026, 11, 28, 9, 40));
        byte[] pdf = {'%', 'P', 'D', 'F'};
        when(receitaRepository.buscarPorPacienteEConsulta(PACIENTE_ID, 10L, StatusConsulta.FINALIZADA))
                .thenReturn(Optional.of(receita));
        when(pdfGenerator.gerar(receita)).thenReturn(pdf);

        assertThat(service.gerarPdfReceita(PACIENTE_ID, 10L)).isEqualTo(pdf);
    }

    @Test
    @DisplayName("Sem receita para a consulta (ou de outro paciente): 'não encontrado' e nenhum PDF é gerado")
    void deveLancarExcecaoQuandoReceitaNaoExiste() {
        when(receitaRepository.buscarPorPacienteEConsulta(PACIENTE_ID, 99L, StatusConsulta.FINALIZADA))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.gerarPdfReceita(PACIENTE_ID, 99L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("Receita médica não encontrada");

        verifyNoInteractions(pdfGenerator);
    }
}
