package br.com.mediclinic.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "receita")
public class Receita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consulta_id", nullable = false, unique = true)
    private Consulta consulta;

    @Column(nullable = false, length = 2000)
    private String conteudo;

    @Column(name = "emitida_em", nullable = false)
    private LocalDateTime emitidaEm;

    protected Receita() {
        // exigido pelo JPA
    }

    public Receita(Consulta consulta, String conteudo, LocalDateTime emitidaEm) {
        this.consulta = consulta;
        this.conteudo = conteudo;
        this.emitidaEm = emitidaEm;
    }

    public Long getId() {
        return id;
    }

    public Consulta getConsulta() {
        return consulta;
    }

    public String getConteudo() {
        return conteudo;
    }

    public LocalDateTime getEmitidaEm() {
        return emitidaEm;
    }
}
