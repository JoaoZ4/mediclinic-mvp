package br.com.mediclinic.repository;

import br.com.mediclinic.model.Medico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MedicoRepository extends JpaRepository<Medico, Long> {

    /** Filtros opcionais: id nulo significa "qualquer". */
    @Query("""
        select distinct m from Medico m
        join fetch m.especialidade e
        left join fetch m.convenios
        where (:especialidadeId is null or e.id = :especialidadeId)
          and (:convenioId is null or exists (
                select 1 from Medico m2 join m2.convenios c
                where m2.id = m.id and c.id = :convenioId))
        order by m.nome
    """)
    List<Medico> buscarPorFiltros(@Param("especialidadeId") Long especialidadeId,
                                  @Param("convenioId") Long convenioId);

    @Query("""
        select m from Medico m
        join fetch m.especialidade
        left join fetch m.convenios
        where m.id = :id
    """)
    Optional<Medico> buscarCompletoPorId(@Param("id") Long id);
}
