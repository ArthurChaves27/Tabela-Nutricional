CREATE TABLE cooperativa_evento (
    ce_codigo BIGINT NOT NULL AUTO_INCREMENT,
    ce_cooperativa_codigo BIGINT NOT NULL,
    ce_criado_por_codigo BIGINT NOT NULL,
    ce_titulo VARCHAR(150) NOT NULL,
    ce_descricao VARCHAR(1000) NULL,
    ce_data_hora DATETIME NOT NULL,
    ce_notificacao_enviada BOOLEAN NOT NULL DEFAULT FALSE,
    ce_criado_em DATETIME NOT NULL,
    PRIMARY KEY (ce_codigo),
    KEY idx_cooperativa_evento_data (ce_cooperativa_codigo, ce_data_hora),
    CONSTRAINT fk_cooperativa_evento_cooperativa
        FOREIGN KEY (ce_cooperativa_codigo) REFERENCES cooperativa (cooCodigo) ON DELETE CASCADE,
    CONSTRAINT fk_cooperativa_evento_criado_por
        FOREIGN KEY (ce_criado_por_codigo) REFERENCES usuario (usu_codigo) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE cooperativa_documento (
    cd_codigo BIGINT NOT NULL AUTO_INCREMENT,
    cd_cooperativa_codigo BIGINT NOT NULL,
    cd_adicionado_por_codigo BIGINT NOT NULL,
    cd_nome VARCHAR(150) NOT NULL,
    cd_url VARCHAR(1000) NOT NULL,
    cd_descricao VARCHAR(500) NULL,
    cd_criado_em DATETIME NOT NULL,
    PRIMARY KEY (cd_codigo),
    KEY idx_cooperativa_documento_data (cd_cooperativa_codigo, cd_criado_em),
    CONSTRAINT fk_cooperativa_documento_cooperativa
        FOREIGN KEY (cd_cooperativa_codigo) REFERENCES cooperativa (cooCodigo) ON DELETE CASCADE,
    CONSTRAINT fk_cooperativa_documento_adicionado_por
        FOREIGN KEY (cd_adicionado_por_codigo) REFERENCES usuario (usu_codigo) ON DELETE CASCADE
) ENGINE=InnoDB;
