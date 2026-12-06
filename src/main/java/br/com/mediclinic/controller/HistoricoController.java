package br.com.mediclinic.controller;

import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.exception.RegraDeNegocioException;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.model.PeriodoHistorico;
import br.com.mediclinic.service.HistoricoService;
import br.com.mediclinic.service.PacienteService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HistoricoController {

    private final HistoricoService historicoService;
    private final PacienteService pacienteService;

    public HistoricoController(HistoricoService historicoService, PacienteService pacienteService) {
        this.historicoService = historicoService;
        this.pacienteService = pacienteService;
    }

    /** Entrada do paciente: informa o CPF e é levado ao seu histórico. */
    @GetMapping("/historico")
    public String consultarPorCpf(@RequestParam(required = false) String cpf, Model model) {
        if (cpf == null || cpf.isBlank()) {
            return "historico/consulta";
        }
        try {
            Paciente paciente = pacienteService.buscarPorCpf(cpf);
            return "redirect:/pacientes/" + paciente.getId() + "/historico";
        } catch (RegraDeNegocioException | RecursoNaoEncontradoException e) {
            model.addAttribute("erro", e.getMessage());
            model.addAttribute("cpfInformado", cpf);
            return "historico/consulta";
        }
    }

    @GetMapping("/pacientes/{pacienteId}/historico")
    public String historico(@PathVariable Long pacienteId,
                            @RequestParam(defaultValue = "6m") String periodo,
                            Model model) {
        Paciente paciente = pacienteService.buscarPorId(pacienteId);

        model.addAttribute("paciente", paciente);
        model.addAttribute("historico", historicoService.obterHistoricoConsultas(pacienteId, periodo));
        model.addAttribute("proximas", historicoService.listarProximasConsultas(pacienteId));
        model.addAttribute("periodoSelecionado", PeriodoHistorico.deCodigo(periodo).getCodigo());
        model.addAttribute("periodos", PeriodoHistorico.values());
        return "historico/lista";
    }

    @GetMapping("/pacientes/{pacienteId}/consultas/{consultaId}/receita/pdf")
    public ResponseEntity<byte[]> baixarReceitaPdf(@PathVariable Long pacienteId,
                                                   @PathVariable Long consultaId) {
        byte[] pdf = historicoService.gerarPdfReceita(pacienteId, consultaId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=receita_consulta_" + consultaId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
