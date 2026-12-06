package br.com.mediclinic.controller;

import br.com.mediclinic.dto.PacienteForm;
import br.com.mediclinic.exception.CpfJaCadastradoException;
import br.com.mediclinic.exception.RegraDeNegocioException;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.service.PacienteService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/pacientes")
public class PacienteController {

    private final PacienteService pacienteService;

    public PacienteController(PacienteService pacienteService) {
        this.pacienteService = pacienteService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("pacientes", pacienteService.listar());
        return "pacientes/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("pacienteForm", new PacienteForm());
        model.addAttribute("convenios", pacienteService.listarConvenios());
        return "pacientes/form";
    }

    @PostMapping
    public String cadastrar(@Valid @ModelAttribute("pacienteForm") PacienteForm form,
                            BindingResult resultado,
                            Model model,
                            RedirectAttributes redirect) {
        if (!resultado.hasErrors()) {
            try {
                Paciente paciente = pacienteService.cadastrar(form.paraRequisicao());
                redirect.addFlashAttribute("sucesso", "Paciente " + paciente.getNome() + " cadastrado com sucesso.");
                return "redirect:/pacientes";
            } catch (CpfJaCadastradoException e) {
                resultado.rejectValue("cpf", "cpf.duplicado", e.getMessage());
            } catch (RegraDeNegocioException e) {
                resultado.reject("regra.negocio", e.getMessage());
            }
        }
        model.addAttribute("convenios", pacienteService.listarConvenios());
        return "pacientes/form";
    }
}
