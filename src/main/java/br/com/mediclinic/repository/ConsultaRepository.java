package br.com.mediclinic.repository;

import br.com.mediclinic.model.Consulta;
import br.com.mediclinic.model.StatusConsulta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    boolean existsByMedicoIdAndDataHora(Long medicoId, LocalDateTime dataHora);

    /** Horários já ocupados do médico no intervalo [inicio, fim). */
    @Query("""
        select c.dataHora from Consulta c
        where c.medico.id = :medicoId
          and c.dataHora >= :inicio
          and c.dataHora < :fim
    """)
    List<LocalDateTime> buscarHorariosOcupados(@Param("medicoId") Long medicoId,
                                               @Param("inicio") LocalDateTime inicio,
                                               @Param("fim") LocalDateTime fim);

    /** Histórico: consultas de um paciente com certo status, da mais recente para a mais antiga. */
    @Query("""
        select c from Consulta c
        join fetch c.medico m
        join fetch m.especialidade
        left join fetch c.receita
        where c.paciente.id = :pacienteId
          and c.status = :status
          and (:dataInicio is null or c.dataHora >= :dataInicio)
        order by c.dataHora desc
    """)
    List<Consulta> buscarPorPacienteEStatus(@Param("pacienteId") Long pacienteId,
                                            @Param("status") StatusConsulta status,
                                            @Param("dataInicio") LocalDateTime dataInicio);

    @Query("""
        select c from Consulta c
        join fetch c.medico m
        join fetch m.especialidade
        where c.paciente.id = :pacienteId
          and c.status = :status
          and c.dataHora >= :aPartirDe
        order by c.dataHora asc
    """)
    List<Consulta> buscarProximas(@Param("pacienteId") Long pacienteId,
                                  @Param("status") StatusConsulta status,
                                  @Param("aPartirDe") LocalDateTime aPartirDe);

    @Query("""
        select c from Consulta c
        join fetch c.paciente
        join fetch c.medico m
        join fetch m.especialidade
        where c.id = :id
    """)
    Optional<Consulta> buscarCompletaPorId(@Param("id") Long id);
}
