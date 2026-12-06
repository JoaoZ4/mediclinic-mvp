package br.com.mediclinic.config;

import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.Convenio;
import br.com.mediclinic.model.Especialidade;
import br.com.mediclinic.model.Medico;
import br.com.mediclinic.model.Paciente;
import br.com.mediclinic.model.Receita;
import br.com.mediclinic.model.StatusConsulta;
import br.com.mediclinic.repository.ConsultaRepository;
import br.com.mediclinic.repository.ConvenioRepository;
import br.com.mediclinic.repository.EspecialidadeRepository;
import br.com.mediclinic.repository.MedicoRepository;
import br.com.mediclinic.repository.PacienteRepository;
import br.com.mediclinic.repository.ReceitaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Carrega dados fictícios para demonstração: especialidades, convênios, médicos,
 * dois pacientes e consultas já finalizadas (com e sem receita) em datas relativas a "hoje".
 * Todos os nomes, CRMs e CPFs abaixo são inventados.
 */
@Component
public class DadosIniciais implements CommandLineRunner {

    private final EspecialidadeRepository especialidades;
    private final ConvenioRepository convenios;
    private final MedicoRepository medicos;
    private final PacienteRepository pacientes;
    private final ConsultaRepository consultas;
    private final ReceitaRepository receitas;
    private final Clock clock;

    public DadosIniciais(EspecialidadeRepository especialidades, ConvenioRepository convenios,
                         MedicoRepository medicos, PacienteRepository pacientes,
                         ConsultaRepository consultas, ReceitaRepository receitas, Clock clock) {
        this.especialidades = especialidades;
        this.convenios = convenios;
        this.medicos = medicos;
        this.pacientes = pacientes;
        this.consultas = consultas;
        this.receitas = receitas;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (especialidades.count() > 0) {
            return;
        }

        Especialidade clinicaGeral = especialidades.save(new Especialidade("Clínica Geral"));
        Especialidade cardiologia = especialidades.save(new Especialidade("Cardiologia"));
        Especialidade dermatologia = especialidades.save(new Especialidade("Dermatologia"));
        Especialidade pediatria = especialidades.save(new Especialidade("Pediatria"));

        Convenio unimed = convenios.save(new Convenio("Unimed"));
        Convenio bradesco = convenios.save(new Convenio("Bradesco Saúde"));
        Convenio amil = convenios.save(new Convenio("Amil"));

        Medico rafael = medicos.save(new Medico("Dr. Rafael Moreira", "CRM/SP 112233", clinicaGeral, List.of(unimed, amil)));
        Medico beatriz = medicos.save(new Medico("Dra. Beatriz Campos", "CRM/SP 223344", clinicaGeral, List.of(unimed, bradesco)));
        Medico helena = medicos.save(new Medico("Dra. Helena Ribeiro", "CRM/SP 334455", cardiologia, List.of(unimed)));
        medicos.save(new Medico("Dr. Marcos Tavares", "CRM/SP 445566", cardiologia, List.of(amil, bradesco)));
        Medico camila = medicos.save(new Medico("Dra. Camila Duarte", "CRM/SP 556677", dermatologia, List.of(unimed, bradesco, amil)));
        medicos.save(new Medico("Dr. André Lacerda", "CRM/SP 667788", pediatria, List.of(amil)));

        Paciente maria = pacientes.save(new Paciente("Maria Silva", "52998224725",
                LocalDate.of(1988, 4, 12), "(34) 99999-1111", "maria.silva@example.com", unimed));
        Paciente joao = pacientes.save(new Paciente("João Souza", "11144477735",
                LocalDate.of(1995, 9, 30), "(34) 98888-2222", null, null));

        LocalDate hoje = LocalDate.now(clock);

        finalizada(maria, helena, hoje.minusDays(12).atTime(9, 0),
                "Losartana potássica 50 mg - 1 comprimido pela manhã, uso contínuo.\n"
                        + "Retorno em 90 dias com exames de sangue e eletrocardiograma.");
        finalizada(maria, rafael, hoje.minusMonths(2).atTime(10, 0),
                "Dipirona 500 mg - 1 comprimido a cada 6 horas, se dor ou febre, por até 3 dias.\n"
                        + "Repouso e hidratação abundante.");
        finalizada(maria, camila, hoje.minusMonths(4).atTime(15, 0),
                "Protetor solar FPS 50 - aplicar pela manhã e reaplicar a cada 3 horas ao sol.\n"
                        + "Hidratante neutro após o banho.");
        finalizada(maria, beatriz, hoje.minusMonths(8).atTime(8, 0), null);

        finalizada(joao, beatriz, hoje.minusDays(20).atTime(14, 0),
                "Ibuprofeno 400 mg - 1 comprimido a cada 8 horas, após as refeições, por até 5 dias.");
    }

    private void finalizada(Paciente paciente, Medico medico, LocalDateTime quando, String receita) {
        Consulta consulta = consultas.save(new Consulta(paciente, medico, quando, StatusConsulta.FINALIZADA));
        if (receita != null) {
            receitas.save(new Receita(consulta, receita, quando.plusMinutes(40)));
        }
    }
}
