package br.com.mediclinic.service;

import br.com.mediclinic.dto.NovoPacienteRequest;
import br.com.mediclinic.exception.CpfInvalidoException;
import br.com.mediclinic.exception.CpfJaCadastradoException;
import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.model.Convenio;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.repository.ConvenioRepository;
import br.com.mediclinic.repository.PacienteRepository;
import br.com.mediclinic.util.CpfUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final ConvenioRepository convenioRepository;

    public PacienteService(PacienteRepository pacienteRepository, ConvenioRepository convenioRepository) {
        this.pacienteRepository = pacienteRepository;
        this.convenioRepository = convenioRepository;
    }

    @Transactional
    public Paciente cadastrar(NovoPacienteRequest dados) {
        String cpf = CpfUtil.normalizar(dados.cpf());
        if (!CpfUtil.valido(cpf)) {
            throw new CpfInvalidoException();
        }
        if (pacienteRepository.existsByCpf(cpf)) {
            throw new CpfJaCadastradoException();
        }

        Convenio convenio = null;
        if (dados.convenioId() != null) {
            convenio = convenioRepository.findById(dados.convenioId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Convênio não encontrado."));
        }

        Paciente paciente = new Paciente(
                dados.nome().trim(),
                cpf,
                dados.dataNascimento(),
                dados.telefone().trim(),
                textoOuNulo(dados.email()),
                convenio);

        try {
            return pacienteRepository.saveAndFlush(paciente);
        } catch (DataIntegrityViolationException e) {
            // duas requisições simultâneas com o mesmo CPF: o banco é a palavra final
            throw new CpfJaCadastradoException();
        }
    }

    @Transactional(readOnly = true)
    public List<Paciente> listar() {
        return pacienteRepository.listarComConvenio();
    }

    @Transactional(readOnly = true)
    public List<Convenio> listarConvenios() {
        return convenioRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Paciente buscarPorId(Long id) {
        return pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado."));
    }

    @Transactional(readOnly = true)
    public Paciente buscarPorCpf(String cpfInformado) {
        String cpf = CpfUtil.normalizar(cpfInformado);
        if (!CpfUtil.valido(cpf)) {
            throw new CpfInvalidoException();
        }
        return pacienteRepository.findByCpf(cpf)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhum paciente cadastrado com este CPF."));
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
