CREATE TABLE notificacao (
    not_codigo BIGINT NOT NULL AUTO_INCREMENT,
    not_destinatario_codigo BIGINT NOT NULL,
    not_remetente_codigo BIGINT NOT NULL,
    not_cooperativa_codigo BIGINT NULL,
    not_tipo VARCHAR(30) NOT NULL,
    not_status_convite VARCHAR(20) NULL,
    not_lida BOOLEAN NOT NULL DEFAULT FALSE,
    not_criada_em DATETIME NOT NULL,
    PRIMARY KEY (not_codigo),
    KEY idx_notificacao_destinatario_data (not_destinatario_codigo, not_criada_em),
    KEY idx_notificacao_convite_pendente (not_destinatario_codigo, not_cooperativa_codigo, not_tipo, not_status_convite),
    CONSTRAINT fk_notificacao_destinatario
        FOREIGN KEY (not_destinatario_codigo) REFERENCES usuario (usu_codigo),
    CONSTRAINT fk_notificacao_remetente
        FOREIGN KEY (not_remetente_codigo) REFERENCES usuario (usu_codigo),
    CONSTRAINT fk_notificacao_cooperativa
        FOREIGN KEY (not_cooperativa_codigo) REFERENCES cooperativa (cooCodigo)
) ENGINE=InnoDB;

CREATE TABLE cooperativa_membro (
    coo_codigo BIGINT NOT NULL,
    usu_codigo BIGINT NOT NULL,
    PRIMARY KEY (coo_codigo, usu_codigo),
    CONSTRAINT fk_cooperativa_membro_cooperativa
        FOREIGN KEY (coo_codigo) REFERENCES cooperativa (cooCodigo) ON DELETE CASCADE,
    CONSTRAINT fk_cooperativa_membro_usuario
        FOREIGN KEY (usu_codigo) REFERENCES usuario (usu_codigo) ON DELETE CASCADE
) ENGINE=InnoDB;
