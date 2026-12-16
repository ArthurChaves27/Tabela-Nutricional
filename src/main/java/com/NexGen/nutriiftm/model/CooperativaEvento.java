package com.NexGen.nutriiftm.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "cooperativa_evento")
@Getter
@Setter
@NoArgsConstructor
public class CooperativaEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ce_codigo")
    private Long codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ce_cooperativa_codigo", nullable = false)
    private Cooperativa cooperativa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ce_criado_por_codigo", nullable = false)
    private Usuario criadoPor;

    @Column(name = "ce_titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "ce_descricao", length = 1000)
    private String descricao;

    @Column(name = "ce_data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Column(name = "ce_notificacao_enviada", nullable = false)
    private boolean notificacaoEnviada;

    @Column(name = "ce_criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @PrePersist
    void aoCriar() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
    }
}
