package br.com.mediclinic.repository;

import br.com.mediclinic.model.Convenio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConvenioRepository extends JpaRepository<Convenio, Long> {

    List<Convenio> findAllByOrderByNomeAsc();
}
