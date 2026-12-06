package br.com.mediclinic.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Registro de uma notificação enviada (no MVP o envio é simulado). */
@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String canal;

    @Column(nullable = false, length = 150)
    private String destinatario;

    @Column(nullable = false, length = 200)
    private String assunto;

    @Column(nullable = false, length = 1000)
    private String mensagem;

    @Column(name = "enviada_em", nullable = false)
    private LocalDateTime enviadaEm;

    protected Notificacao() {
        // exigido pelo JPA
    }

    public Notificacao(String canal, String destinatario, String assunto, String mensagem,
                       LocalDateTime enviadaEm) {
        this.canal = canal;
        this.destinatario = destinatario;
        this.assunto = assunto;
        this.mensagem = mensagem;
        this.enviadaEm = enviadaEm;
    }

    public Long getId() {
        return id;
    }

    public String getCanal() {
        return canal;
    }

    public String getDestinatario() {
        return destinatario;
    }

    public String getAssunto() {
        return assunto;
    }

    public String getMensagem() {
        return mensagem;
    }

    public LocalDateTime getEnviadaEm() {
        return enviadaEm;
    }
}
