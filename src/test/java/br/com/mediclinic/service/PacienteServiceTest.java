package br.com.mediclinic.service;

import br.com.mediclinic.dto.NovoPacienteRequest;
import br.com.mediclinic.exception.CpfInvalidoException;
import br.com.mediclinic.exception.CpfJaCadastradoException;
import br.com.mediclinic.exception.RecursoNaoEncontradoException;
import br.com.mediclinic.model.Convenio;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.repository.ConvenioRepository;
import br.com.mediclinic.repository.PacienteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PacienteServiceTest {

    @Mock
    private PacienteRepository pacienteRepository;

    @Mock
    private ConvenioRepository convenioRepository;

    @InjectMocks
    private PacienteService service;

    private NovoPacienteRequest requisicao(String cpf, Long convenioId) {
        return new NovoPacienteRequest("  Maria Souza ", cpf, LocalDate.of(1990, 5, 20),
                " (34) 99999-0000 ", "   ", convenioId);
    }

    @Test
    @DisplayName("Cadastra paciente guardando CPF só com dígitos, textos sem espaços sobrando e e-mail em branco como nulo")
    void deveCadastrarNormalizandoOsDados() {
        when(pacienteRepository.existsByCpf("52998224725")).thenReturn(false);
        when(pacienteRepository.saveAndFlush(any(Paciente.class))).thenAnswer(inv -> inv.getArgument(0));

        service.cadastrar(requisicao("529.982.247-25", null));

        ArgumentCaptor<Paciente> captor = ArgumentCaptor.forClass(Paciente.class);
        verify(pacienteRepository).saveAndFlush(captor.capture());
        Paciente salvo = captor.getValue();
        assertThat(salvo.getNome()).isEqualTo("Maria Souza");
        assertThat(salvo.getCpf()).isEqualTo("52998224725");
        assertThat(salvo.getTelefone()).isEqualTo("(34) 99999-0000");
        assertThat(salvo.getEmail()).isNull();
        assertThat(salvo.getConvenio()).isNull();
    }

    @Test
    @DisplayName("Associa o convênio informado ao paciente")
    void deveAssociarConvenio() {
        Convenio unimed = new Convenio("Unimed");
        when(pacienteRepository.existsByCpf("52998224725")).thenReturn(false);
        when(convenioRepository.findById(1L)).thenReturn(Optional.of(unimed));
        when(pacienteRepository.saveAndFlush(any(Paciente.class))).thenAnswer(inv -> inv.getArgument(0));

        Paciente salvo = service.cadastrar(requisicao("52998224725", 1L));

        assertThat(salvo.getConvenio()).isSameAs(unimed);
    }

    @Test
    @DisplayName("Impede CPF duplicado e não grava nada")
    void deveImpedirCpfDuplicado() {
        when(pacienteRepository.existsByCpf("52998224725")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(requisicao("529.982.247-25", null)))
                .isInstanceOf(CpfJaCadastradoException.class)
                .hasMessageContaining("CPF");

        verify(pacienteRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Rejeita CPF inválido antes de consultar o banco")
    void deveRejeitarCpfInvalido() {
        assertThatThrownBy(() -> service.cadastrar(requisicao("111.111.111-11", null)))
                .isInstanceOf(CpfInvalidoException.class);

        verifyNoInteractions(pacienteRepository, convenioRepository);
    }

    @Test
    @DisplayName("Falha quando o convênio informado não existe")
    void deveFalharComConvenioInexistente() {
        when(pacienteRepository.existsByCpf("52998224725")).thenReturn(false);
        when(convenioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cadastrar(requisicao("52998224725", 99L)))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("Convênio");

        verify(pacienteRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Duas requisições simultâneas com o mesmo CPF: a violação do banco vira 'CPF já cadastrado'")
    void deveTraduzirViolacaoDeUnicidadeDoBanco() {
        when(pacienteRepository.existsByCpf("52998224725")).thenReturn(false);
        when(pacienteRepository.saveAndFlush(any(Paciente.class)))
                .thenThrow(new DataIntegrityViolationException("uk_cpf"));

        assertThatThrownBy(() -> service.cadastrar(requisicao("52998224725", null)))
                .isInstanceOf(CpfJaCadastradoException.class);
    }

    @Test
    @DisplayName("Busca por CPF informa quando não há paciente cadastrado")
    void deveInformarPacienteNaoEncontradoPorCpf() {
        when(pacienteRepository.findByCpf("52998224725")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorCpf("529.982.247-25"))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
