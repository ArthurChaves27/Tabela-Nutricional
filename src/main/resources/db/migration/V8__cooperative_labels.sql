ALTER TABLE tabelanutricional
    ADD COLUMN coo_codigo BIGINT NULL AFTER usu_codigo,
    ADD KEY idx_tabelanutricional_cooperativa (coo_codigo),
    ADD CONSTRAINT fk_tabelanutricional_cooperativa
        FOREIGN KEY (coo_codigo) REFERENCES cooperativa (cooCodigo) ON DELETE SET NULL;
