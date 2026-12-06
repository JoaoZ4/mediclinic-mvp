package br.com.mediclinic.repository;

import br.com.mediclinic.model.Receita;
import br.com.mediclinic.model.StatusConsulta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReceitaRepository extends JpaRepository<Receita, Long> {

    /** Só devolve a receita se a consulta pertencer ao paciente informado e estiver finalizada. */
    @Query("""
        select r from Receita r
        join fetch r.consulta c
        join fetch c.paciente p
        join fetch c.medico m
        join fetch m.especialidade
        where p.id = :pacienteId
          and c.id = :consultaId
          and c.status = :status
    """)
    Optional<Receita> buscarPorPacienteEConsulta(@Param("pacienteId") Long pacienteId,
                                                 @Param("consultaId") Long consultaId,
                                                 @Param("status") StatusConsulta status);
}
