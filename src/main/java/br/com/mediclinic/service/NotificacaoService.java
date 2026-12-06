package br.com.mediclinic.service;

import br.com.mediclinic.model.Notificacao;
import br.com.mediclinic.repository.NotificacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;

    public NotificacaoService(NotificacaoRepository notificacaoRepository) {
        this.notificacaoRepository = notificacaoRepository;
    }

    @Transactional(readOnly = true)
    public List<Notificacao> listarRecentes() {
        return notificacaoRepository.findTop50ByOrderByEnviadaEmDescIdDesc();
    }
}
