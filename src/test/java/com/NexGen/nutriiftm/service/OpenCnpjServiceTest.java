package com.NexGen.nutriiftm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OpenCnpjServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void aceitaSomenteCnpjAtivoComNaturezaJuridica2143() throws Exception {
        JsonNode dados = objectMapper.readTree("""
                {"situacao_cadastral":"Ativa","codigo_natureza_juridica":"2143"}
                """);

        assertDoesNotThrow(() -> OpenCnpjService.validarElegibilidade(dados));
    }

    @Test
    void rejeitaCnpjComSituacaoDiferenteDeAtiva() throws Exception {
        JsonNode dados = objectMapper.readTree("""
                {"situacao_cadastral":"Baixada","codigo_natureza_juridica":"2143"}
                """);

        assertThrows(
                OpenCnpjService.CnpjNaoElegivelException.class,
                () -> OpenCnpjService.validarElegibilidade(dados));
    }

    @Test
    void rejeitaNaturezaJuridicaDiferenteDe2143() throws Exception {
        JsonNode dados = objectMapper.readTree("""
                {"situacao_cadastral":"Ativa","codigo_natureza_juridica":"3999"}
                """);

        assertThrows(
                OpenCnpjService.CnpjNaoElegivelException.class,
                () -> OpenCnpjService.validarElegibilidade(dados));
    }

    @Test
    void rejeitaCamposDeElegibilidadeAusentes() throws Exception {
        JsonNode dados = objectMapper.readTree("{}");

        assertThrows(
                OpenCnpjService.CnpjNaoElegivelException.class,
                () -> OpenCnpjService.validarElegibilidade(dados));
    }
}
