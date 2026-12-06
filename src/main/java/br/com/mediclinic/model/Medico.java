package br.com.mediclinic.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "medico")
public class Medico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 30)
    private String crm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "especialidade_id")
    private Especialidade especialidade;

    @ManyToMany
    @JoinTable(name = "medico_convenio",
            joinColumns = @JoinColumn(name = "medico_id"),
            inverseJoinColumns = @JoinColumn(name = "convenio_id"))
    private Set<Convenio> convenios = new LinkedHashSet<>();

    protected Medico() {
        // exigido pelo JPA
    }

    public Medico(String nome, String crm, Especialidade especialidade, Collection<Convenio> convenios) {
        this.nome = nome;
        this.crm = crm;
        this.especialidade = especialidade;
        this.convenios.addAll(convenios);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCrm() {
        return crm;
    }

    public Especialidade getEspecialidade() {
        return especialidade;
    }

    public Set<Convenio> getConvenios() {
        return Collections.unmodifiableSet(convenios);
    }
}
