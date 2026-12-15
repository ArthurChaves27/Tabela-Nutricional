SET @v6_ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'tabelanutricional'
          AND column_name = 'tabMedidaCaseira'
    ),
    'SELECT 1',
    'ALTER TABLE tabelanutricional ADD COLUMN tabMedidaCaseira VARCHAR(255) NULL'
);
PREPARE v6_statement FROM @v6_ddl;
EXECUTE v6_statement;
DEALLOCATE PREPARE v6_statement;
