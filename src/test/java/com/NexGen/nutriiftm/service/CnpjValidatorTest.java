package com.NexGen.nutriiftm.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CnpjValidatorTest {

    @Test
    void aceitaCnpjValidoComOuSemMascara() {
        assertTrue(CnpjValidator.valido("11.222.333/0001-81"));
        assertTrue(CnpjValidator.valido("11222333000181"));
        assertTrue(CnpjValidator.valido("12.ABC.345/01DE-35"));
    }

    @Test
    void rejeitaCnpjComDigitoVerificadorIncorretoOuDigitosRepetidos() {
        assertFalse(CnpjValidator.valido("11.222.333/0001-80"));
        assertFalse(CnpjValidator.valido("00.000.000/0000-00"));
    }

    @Test
    void normalizaMascaraDoCnpj() {
        assertEquals("11222333000181", CnpjValidator.normalizar("11.222.333/0001-81"));
        assertEquals("12ABC34501DE35", CnpjValidator.normalizar("12.abc.345/01de-35"));
    }
}
