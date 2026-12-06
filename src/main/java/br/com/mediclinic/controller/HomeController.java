package br.com.mediclinic.controller;

import br.com.mediclinic.service.NotificacaoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final NotificacaoService notificacaoService;

    public HomeController(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @GetMapping("/")
    public String inicio() {
        return "index";
    }

    /** Caixa de saída das notificações (no MVP, o envio é simulado). */
    @GetMapping("/notificacoes")
    public String notificacoes(Model model) {
        model.addAttribute("notificacoes", notificacaoService.listarRecentes());
        return "notificacoes/lista";
    }
}
