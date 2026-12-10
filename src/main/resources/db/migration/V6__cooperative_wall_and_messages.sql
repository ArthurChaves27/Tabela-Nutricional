CREATE TABLE cooperativa_mensagem (
    cm_codigo BIGINT NOT NULL AUTO_INCREMENT,
    cm_cooperativa_codigo BIGINT NOT NULL,
    cm_autor_codigo BIGINT NOT NULL,
    cm_destinatario_codigo BIGINT NULL,
    cm_tipo VARCHAR(20) NOT NULL,
    cm_texto VARCHAR(1000) NOT NULL,
    cm_criada_em DATETIME NOT NULL,
    PRIMARY KEY (cm_codigo),
    KEY idx_cooperativa_mensagem_cooperativa_data (cm_cooperativa_codigo, cm_criada_em),
    KEY idx_cooperativa_mensagem_destinatario (cm_destinatario_codigo, cm_criada_em),
    CONSTRAINT fk_cooperativa_mensagem_cooperativa
        FOREIGN KEY (cm_cooperativa_codigo) REFERENCES cooperativa (cooCodigo) ON DELETE CASCADE,
    CONSTRAINT fk_cooperativa_mensagem_autor
        FOREIGN KEY (cm_autor_codigo) REFERENCES usuario (usu_codigo) ON DELETE CASCADE,
    CONSTRAINT fk_cooperativa_mensagem_destinatario
        FOREIGN KEY (cm_destinatario_codigo) REFERENCES usuario (usu_codigo) ON DELETE CASCADE
) ENGINE=InnoDB;

ALTER TABLE notificacao
    ADD COLUMN not_mensagem VARCHAR(1000) NULL AFTER not_lida,
    DROP FOREIGN KEY fk_notificacao_cooperativa,
    ADD CONSTRAINT fk_notificacao_cooperativa
        FOREIGN KEY (not_cooperativa_codigo) REFERENCES cooperativa (cooCodigo) ON DELETE CASCADE;

