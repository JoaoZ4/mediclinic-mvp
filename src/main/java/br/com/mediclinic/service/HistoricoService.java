package br.com.mediclinic.service;

import br.com.mediclinic.dto.HistoricoConsultaDTO;
import br.com.mediclinic.dto.ProximaConsultaDTO;
import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.PeriodoHistorico;
import br.com.mediclinic.model.Receita;
import br.com.mediclinic.model.StatusConsulta;
import br.com.mediclinic.repository.ConsultaRepository;
import br.com.mediclinic.repository.ReceitaRepository;
import br.com.mediclinic.util.PdfReceitaGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class HistoricoService {

    private final ConsultaRepository consultaRepository;
    private final ReceitaRepository receitaRepository;
    private final PdfReceitaGenerator pdfGenerator;
    private final Clock clock;

    public HistoricoService(ConsultaRepository consultaRepository,
                            ReceitaRepository receitaRepository,
                            PdfReceitaGenerator pdfGenerator,
                            Clock clock) {
        this.consultaRepository = consultaRepository;
        this.receitaRepository = receitaRepository;
        this.pdfGenerator = pdfGenerator;
        this.clock = clock;
    }

    /** Consultas finalizadas do paciente no período (1m, 3m, 6m, 1a ou todos), mais recentes primeiro. */
    @Transactional(readOnly = true)
    public List<HistoricoConsultaDTO> obterHistoricoConsultas(Long pacienteId, String periodo) {
        LocalDateTime dataInicio = PeriodoHistorico.deCodigo(periodo)
                .dataDeCorte(LocalDateTime.now(clock))
                .orElse(null);

        return consultaRepository.buscarPorPacienteEStatus(pacienteId, StatusConsulta.FINALIZADA, dataInicio)
                .stream()
                .map(consulta -> mapearParaDTO(pacienteId, consulta))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProximaConsultaDTO> listarProximasConsultas(Long pacienteId) {
        return consultaRepository.buscarProximas(pacienteId, StatusConsulta.AGENDADA, LocalDateTime.now(clock))
                .stream()
                .map(consulta -> new ProximaConsultaDTO(
                        consulta.getId(),
                        consulta.getDataHora(),
                        consulta.getMedico().getNome(),
                        consulta.getMedico().getEspecialidade().getNome()))
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] gerarPdfReceita(Long pacienteId, Long consultaId) {
        Receita receita = receitaRepository
                .buscarPorPacienteEConsulta(pacienteId, consultaId, StatusConsulta.FINALIZADA)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Receita médica não encontrada para esta consulta."));
        return pdfGenerator.gerar(receita);
    }

    private HistoricoConsultaDTO mapearParaDTO(Long pacienteId, Consulta consulta) {
        boolean possuiReceita = consulta.getReceita() != null;
        String urlPdf = possuiReceita
                ? String.format("/pacientes/%d/consultas/%d/receita/pdf", pacienteId, consulta.getId())
                : null;

        return new HistoricoConsultaDTO(
                consulta.getId(),
                consulta.getDataHora(),
                consulta.getMedico().getNome(),
                consulta.getMedico().getCrm(),
                consulta.getMedico().getEspecialidade().getNome(),
                possuiReceita,
                urlPdf);
    }
}
