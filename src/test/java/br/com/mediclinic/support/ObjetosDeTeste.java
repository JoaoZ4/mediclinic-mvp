package br.com.mediclinic.support;

import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Especialidade;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.model.Receita;
import br.com.mediclinic.model.StatusConsulta;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Fábricas de objetos para os testes unitários (as entidades não expõem setter de id). */
public final class ObjetosDeTeste {

    public static final String CPF_VALIDO = "52998224725";

    private ObjetosDeTeste() {
    }

    public static Especialidade especialidade(String nome) {
        return new Especialidade(nome);
    }

    public static Medico medico(Long id, String nome, String crm, Especialidade especialidade) {
        Medico medico = new Medico(nome, crm, especialidade, List.of());
        ReflectionTestUtils.setField(medico, "id", id);
        return medico;
    }

    public static Paciente paciente(Long id, String nome, String cpf, String email, String telefone) {
        Paciente paciente = new Paciente(nome, cpf, LocalDate.of(1990, 1, 1), telefone, email, null);
        ReflectionTestUtils.setField(paciente, "id", id);
        return paciente;
    }

    public static Consulta consulta(Long id, Paciente paciente, Medico medico,
                                    LocalDateTime dataHora, StatusConsulta status) {
        Consulta consulta = new Consulta(paciente, medico, dataHora, status);
        ReflectionTestUtils.setField(consulta, "id", id);
        return consulta;
    }

    /** Cria a receita e já a liga à consulta (lado inverso da associação). */
    public static Receita receita(Long id, Consulta consulta, String conteudo, LocalDateTime emitidaEm) {
        Receita receita = new Receita(consulta, conteudo, emitidaEm);
        ReflectionTestUtils.setField(receita, "id", id);
        ReflectionTestUtils.setField(consulta, "receita", receita);
        return receita;
    }
}
