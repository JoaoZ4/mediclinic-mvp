package br.com.mediclinic.controller;

import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.exception.RegraDeNegocioException;
import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.service.AgendamentoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/agendamento")
public class AgendamentoController {

    private final AgendamentoService agendamentoService;

    public AgendamentoController(AgendamentoService agendamentoService) {
        this.agendamentoService = agendamentoService;
    }

    /** Passo 1: escolher especialidade/convênio e ver os médicos que atendem. */
    @GetMapping
    public String buscarMedicos(@RequestParam(required = false) Long especialidadeId,
                                @RequestParam(required = false) Long convenioId,
                                Model model) {
        model.addAttribute("especialidades", agendamentoService.listarEspecialidades());
        model.addAttribute("convenios", agendamentoService.listarConvenios());
        model.addAttribute("medicos", agendamentoService.buscarMedicos(especialidadeId, convenioId));
        model.addAttribute("especialidadeId", especialidadeId);
        model.addAttribute("convenioId", convenioId);
        return "agendamento/buscar";
    }

    /** Passo 2: ver os horários livres do médico em uma data e confirmar com o CPF. */
    @GetMapping("/medicos/{medicoId}")
    public String horarios(@PathVariable Long medicoId,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                           Model model) {
        Medico medico = agendamentoService.buscarMedico(medicoId);
        LocalDate dataEscolhida = data != null
                ? data
                : agendamentoService.primeiraDataDisponivel(medicoId).orElse(agendamentoService.dataMinima());

        List<LocalDateTime> horarios;
        try {
            horarios = agendamentoService.horariosLivres(medicoId, dataEscolhida);
        } catch (RegraDeNegocioException e) {
            horarios = List.of();
            model.addAttribute("erro", e.getMessage());
        }

        model.addAttribute("medico", medico);
        model.addAttribute("data", dataEscolhida);
        model.addAttribute("dataMinima", agendamentoService.dataMinima());
        model.addAttribute("dataMaxima", agendamentoService.dataMaxima());
        model.addAttribute("horarios", horarios);
        return "agendamento/horarios";
    }

    /** Passo 3: grava o agendamento (padrão Post/Redirect/Get). */
    @PostMapping
    public String agendar(@RequestParam String cpf,
                          @RequestParam Long medicoId,
                          @RequestParam(required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataHora,
                          RedirectAttributes redirect) {
        try {
            Consulta consulta = agendamentoService.agendar(cpf, medicoId, dataHora);
            return "redirect:/agendamento/confirmacao/" + consulta.getId();
        } catch (RegraDeNegocioException | RecursoNaoEncontradoException e) {
            redirect.addFlashAttribute("erro", e.getMessage());
            redirect.addFlashAttribute("cpfInformado", cpf);
            String data = dataHora != null ? "?data=" + dataHora.toLocalDate() : "";
            return "redirect:/agendamento/medicos/" + medicoId + data;
        }
    }

    @GetMapping("/confirmacao/{consultaId}")
    public String confirmacao(@PathVariable Long consultaId, Model model) {
        model.addAttribute("consulta", agendamentoService.buscarConsulta(consultaId));
        return "agendamento/confirmacao";
    }
}
