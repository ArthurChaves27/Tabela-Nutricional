package com.NexGen.nutriiftm.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notificacao")
@Getter
@Setter
@NoArgsConstructor
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "not_codigo")
    private Long notCodigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "not_destinatario_codigo", nullable = false)
    private Usuario destinatario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "not_remetente_codigo", nullable = false)
    private Usuario remetente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "not_cooperativa_codigo")
    private Cooperativa cooperativa;

    @Enumerated(EnumType.STRING)
    @Column(name = "not_tipo", nullable = false, length = 30)
    private Tipo tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "not_status_convite", length = 20)
    private StatusConvite statusConvite;

    @Column(name = "not_lida", nullable = false)
    private boolean lida;

    @Column(name = "not_mensagem", length = 1000)
    private String mensagem;

    @Column(name = "not_criada_em", nullable = false)
    private LocalDateTime criadaEm;

    @PrePersist
    void aoCriar() {
        if (criadaEm == null) {
            criadaEm = LocalDateTime.now();
        }
    }

    public enum Tipo {
        NOVO_SEGUIDOR,
        CONVITE_COOPERATIVA,
        MENSAGEM_COOPERATIVA,
        EVENTO_COOPERATIVA
    }

    public enum StatusConvite {
        PENDENTE,
        ACEITO,
        RECUSADO
    }
}
