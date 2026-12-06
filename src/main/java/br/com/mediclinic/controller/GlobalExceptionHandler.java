package br.com.mediclinic.controller;

import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.exception.RegraDeNegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Tratamento central de erros: o usuário vê uma página amigável em vez de um stack trace. */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String naoEncontrado(RecursoNaoEncontradoException e, Model model) {
        model.addAttribute("titulo", "Não encontrado");
        model.addAttribute("mensagem", e.getMessage());
        return "erro";
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String regraDeNegocio(RegraDeNegocioException e, Model model) {
        model.addAttribute("titulo", "Não foi possível concluir");
        model.addAttribute("mensagem", e.getMessage());
        return "erro";
    }
}
