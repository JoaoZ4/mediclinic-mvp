package br.com.mediclinic.integration;

import br.com.mediclinic.dto.HistoricoConsultaDTO;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.repository.ConvenioRepository;
import br.com.mediclinic.repository.EspecialidadeRepository;
import br.com.mediclinic.repository.MedicoRepository;
import br.com.mediclinic.repository.PacienteRepository;
import br.com.mediclinic.service.AgendamentoService;
import br.com.mediclinic.service.HistoricoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Teste de ponta a ponta: sobe o contexto completo (controllers, serviços, JPA/H2, Thymeleaf)
 * e exercita as User Stories pelo HTTP, com os dados fictícios de {@code DadosIniciais}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FluxoMvpIntegrationTest {

    private static final String CPF_MARIA = "529.982.247-25";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PacienteRepository pacienteRepository;
    @Autowired
    private MedicoRepository medicoRepository;
    @Autowired
    private EspecialidadeRepository especialidadeRepository;
    @Autowired
    private ConvenioRepository convenioRepository;
    @Autowired
    private AgendamentoService agendamentoService;
    @Autowired
    private HistoricoService historicoService;

    private Long idDoPaciente(String cpfComPontuacao) {
        return pacienteRepository.findByCpf(cpfComPontuacao.replaceAll("\\D", "")).orElseThrow().getId();
    }

    // ---------- páginas básicas ----------

    @Test
    @DisplayName("As páginas principais carregam")
    void paginasPrincipaisCarregam() throws Exception {
        for (String url : List.of("/", "/pacientes", "/pacientes/novo", "/agendamento", "/historico", "/notificacoes")) {
            mockMvc.perform(get(url)).andExpect(status().isOk());
        }
    }

    // ---------- US: cadastro de paciente ----------

    @Test
    @DisplayName("Cadastro: grava paciente válido e impede um segundo cadastro com o mesmo CPF")
    void cadastraPacienteEImpedeCpfDuplicado() throws Exception {
        var cadastro = post("/pacientes")
                .param("nome", "Carlos Pereira")
                .param("cpf", "390.533.447-05")
                .param("dataNascimento", "1990-05-20")
                .param("telefone", "(34) 97777-3333")
                .param("email", "carlos@example.com");

        mockMvc.perform(cadastro)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes"))
                .andExpect(flash().attributeExists("sucesso"));
        assertThat(pacienteRepository.existsByCpf("39053344705")).isTrue();

        mockMvc.perform(cadastro)
                .andExpect(status().isOk())
                .andExpect(view().name("pacientes/form"))
                .andExpect(model().attributeHasFieldErrors("pacienteForm", "cpf"))
                .andExpect(content().string(containsString("Já existe um paciente cadastrado com este CPF")));
    }

    @Test
    @DisplayName("Cadastro: campos obrigatórios e CPF inválido voltam ao formulário com os erros")
    void rejeitaCadastroInvalido() throws Exception {
        mockMvc.perform(post("/pacientes")
                        .param("nome", "")
                        .param("cpf", "123")
                        .param("dataNascimento", "")
                        .param("telefone", "")
                        .param("email", "isso-nao-e-email"))
                .andExpect(status().isOk())
                .andExpect(view().name("pacientes/form"))
                .andExpect(model().attributeHasFieldErrors("pacienteForm", "nome", "cpf", "dataNascimento", "telefone", "email"));
    }

    // ---------- US: agendamento de consulta ----------

    @Test
    @DisplayName("Agendamento: filtra médicos por especialidade e convênio (Cardiologia + Amil = só o Dr. Marcos)")
    void filtraMedicosPorEspecialidadeEConvenio() throws Exception {
        Long cardiologia = especialidadeRepository.findAll().stream()
                .filter(e -> e.getNome().equals("Cardiologia")).findFirst().orElseThrow().getId();
        Long amil = convenioRepository.findAll().stream()
                .filter(c -> c.getNome().equals("Amil")).findFirst().orElseThrow().getId();

        mockMvc.perform(get("/agendamento")
                        .param("especialidadeId", cardiologia.toString())
                        .param("convenioId", amil.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dr. Marcos Tavares")))
                .andExpect(content().string(not(containsString("Dra. Helena Ribeiro"))))
                .andExpect(content().string(not(containsString("Dr. Rafael Moreira"))));
    }

    @Test
    @DisplayName("Agendamento: reserva um horário livre, confirma, notifica por e-mail e não deixa reservar o mesmo horário de novo")
    void agendaConsultaNotificaEImpedeDuploAgendamento() throws Exception {
        Paciente ana = pacienteRepository.save(new Paciente("Ana Teste Email", "16899535009",
                LocalDate.of(1992, 3, 8), "(34) 96666-4444", "ana.teste@example.com", null));
        Long medicoId = medicoRepository.findAll().get(0).getId();
        LocalDate data = agendamentoService.primeiraDataDisponivel(medicoId).orElseThrow();
        LocalDateTime horario = agendamentoService.horariosLivres(medicoId, data).get(0);

        // a página de horários oferece o formulário de confirmação
        mockMvc.perform(get("/agendamento/medicos/{id}", medicoId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirmar agendamento")));

        var agendar = post("/agendamento")
                .param("cpf", "168.995.350-09")
                .param("medicoId", medicoId.toString())
                .param("dataHora", horario.toString());

        MvcResult resultado = mockMvc.perform(agendar)
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String confirmacao = resultado.getResponse().getRedirectedUrl();
        assertThat(confirmacao).startsWith("/agendamento/confirmacao/");

        mockMvc.perform(get(confirmacao))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Consulta agendada!")))
                .andExpect(content().string(containsString("Ana Teste Email")));

        // a notificação de confirmação foi registrada (envio simulado)
        mockMvc.perform(get("/notificacoes"))
                .andExpect(content().string(containsString("ana.teste@example.com")))
                .andExpect(content().string(containsString("E-MAIL")));

        // a consulta aparece nas próximas consultas do paciente
        mockMvc.perform(get("/pacientes/{id}/historico", ana.getId()))
                .andExpect(content().string(containsString("Próximas consultas")));

        // segunda tentativa no mesmo horário: volta para a tela do médico com erro amigável
        mockMvc.perform(agendar)
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("erro"));
    }

    @Test
    @DisplayName("Agendamento: paciente sem e-mail recebe a confirmação por SMS")
    void pacienteSemEmailRecebeSms() throws Exception {
        pacienteRepository.save(new Paciente("Bruno Teste SMS", "74697131401",
                LocalDate.of(1985, 7, 1), "(34) 95555-5555", null, null));
        Long medicoId = medicoRepository.findAll().get(1).getId();
        LocalDate data = agendamentoService.primeiraDataDisponivel(medicoId).orElseThrow();
        LocalDateTime horario = agendamentoService.horariosLivres(medicoId, data).get(0);

        mockMvc.perform(post("/agendamento")
                        .param("cpf", "746.971.314-01")
                        .param("medicoId", medicoId.toString())
                        .param("dataHora", horario.toString()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/notificacoes"))
                .andExpect(content().string(containsString("(34) 95555-5555")))
                .andExpect(content().string(containsString("SMS")));
    }

    @Test
    @DisplayName("Agendamento: CPF não cadastrado volta com mensagem pedindo o cadastro")
    void agendamentoComCpfNaoCadastrado() throws Exception {
        Long medicoId = medicoRepository.findAll().get(2).getId();
        LocalDate data = agendamentoService.primeiraDataDisponivel(medicoId).orElseThrow();
        LocalDateTime horario = agendamentoService.horariosLivres(medicoId, data).get(0);

        mockMvc.perform(post("/agendamento")
                        .param("cpf", "935.411.347-80") // CPF válido (dígitos conferem), mas sem cadastro na base
                        .param("medicoId", medicoId.toString())
                        .param("dataHora", horario.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("erro", containsString("cadastro")));
    }

    // ---------- US: histórico de consultas e receitas ----------

    @Test
    @DisplayName("Histórico: o filtro de período mostra só as consultas dentro do período")
    void historicoFiltraPorPeriodo() throws Exception {
        Long mariaId = idDoPaciente(CPF_MARIA);

        // 1 mês: só a consulta de 12 dias atrás (Cardiologia)
        mockMvc.perform(get("/pacientes/{id}/historico", mariaId).param("periodo", "1m"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dra. Helena Ribeiro")))
                .andExpect(content().string(not(containsString("Dr. Rafael Moreira"))));

        // 6 meses: inclui as de 2 e 4 meses atrás, mas não a de 8 meses
        mockMvc.perform(get("/pacientes/{id}/historico", mariaId).param("periodo", "6m"))
                .andExpect(content().string(containsString("Dr. Rafael Moreira")))
                .andExpect(content().string(containsString("Dra. Camila Duarte")))
                .andExpect(content().string(not(containsString("Dra. Beatriz Campos"))));

        // todos: inclui a de 8 meses atrás
        mockMvc.perform(get("/pacientes/{id}/historico", mariaId).param("periodo", "todos"))
                .andExpect(content().string(containsString("Dra. Beatriz Campos")))
                .andExpect(content().string(containsString("Sem receita")));
    }

    @Test
    @DisplayName("Histórico: período inválido responde 400 com mensagem")
    void historicoComPeriodoInvalido() throws Exception {
        mockMvc.perform(get("/pacientes/{id}/historico", idDoPaciente(CPF_MARIA)).param("periodo", "2m"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Período inválido")));
    }

    @Test
    @DisplayName("Histórico: a entrada por CPF leva ao histórico, e CPF inválido ou desconhecido mostra erro")
    void historicoPorCpf() throws Exception {
        mockMvc.perform(get("/historico").param("cpf", CPF_MARIA))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/" + idDoPaciente(CPF_MARIA) + "/historico"));

        mockMvc.perform(get("/historico").param("cpf", "123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CPF inválido")));

        mockMvc.perform(get("/historico").param("cpf", "935.411.347-80"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nenhum paciente cadastrado com este CPF")));
    }

    @Test
    @DisplayName("Receita: baixa o PDF da própria consulta e nega a receita de outro paciente")
    void baixaReceitaEmPdf() throws Exception {
        Long mariaId = idDoPaciente(CPF_MARIA);
        Long joaoId = idDoPaciente("111.444.777-35");
        HistoricoConsultaDTO comReceita = historicoService.obterHistoricoConsultas(mariaId, "todos").stream()
                .filter(HistoricoConsultaDTO::possuiReceita).findFirst().orElseThrow();

        MvcResult resultado = mockMvc.perform(get(comReceita.urlDownloadPdf()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("receita_consulta_")))
                .andReturn();
        byte[] corpo = resultado.getResponse().getContentAsByteArray();
        assertThat(new String(corpo, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        // a mesma consulta, pedida por outro paciente, não revela a receita
        mockMvc.perform(get("/pacientes/{p}/consultas/{c}/receita/pdf", joaoId, comReceita.consultaId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Médico existente em lista de médicos está carregado com especialidade (sem LazyInitializationException)")
    void medicosCarregadosComEspecialidade() {
        List<Medico> medicos = agendamentoService.buscarMedicos(null, null);

        assertThat(medicos).hasSize(6);
        assertThat(medicos).allSatisfy(m -> assertThat(m.getEspecialidade().getNome()).isNotBlank());
    }
}
