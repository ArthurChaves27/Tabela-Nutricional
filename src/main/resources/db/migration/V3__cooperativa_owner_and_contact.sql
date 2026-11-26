ALTER TABLE cooperativa
    ADD COLUMN cooTelefone VARCHAR(30) NULL,
    ADD COLUMN cooDonoCodigo BIGINT NULL,
    ADD UNIQUE KEY uk_cooperativa_cnpj (cooCNPJ(18)),
    ADD KEY idx_cooperativa_dono (cooDonoCodigo),
    ADD CONSTRAINT fk_cooperativa_dono
        FOREIGN KEY (cooDonoCodigo) REFERENCES usuario (usu_codigo);
