package br.com.mediclinic.repository;

import br.com.mediclinic.model.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    Optional<Paciente> findByCpf(String cpf);

    boolean existsByCpf(String cpf);

    @Query("select p from Paciente p left join fetch p.convenio order by p.nome")
    List<Paciente> listarComConvenio();
}
