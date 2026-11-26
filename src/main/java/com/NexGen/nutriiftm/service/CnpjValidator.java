package com.NexGen.nutriiftm.service;

import java.util.Locale;

public final class CnpjValidator {

    private static final int[] PESOS_PRIMEIRO_DIGITO = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_SEGUNDO_DIGITO = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private CnpjValidator() {
    }

    public static String normalizar(String cnpj) {
        return cnpj == null ? "" : cnpj.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    public static boolean valido(String cnpj) {
        String digitos = normalizar(cnpj);
        if (!digitos.matches("[A-Z0-9]{12}[0-9]{2}") || digitos.chars().distinct().count() == 1) {
            return false;
        }

        int primeiro = calcularDigito(digitos.substring(0, 12), PESOS_PRIMEIRO_DIGITO);
        int segundo = calcularDigito(digitos.substring(0, 12) + primeiro, PESOS_SEGUNDO_DIGITO);
        return digitos.charAt(12) - '0' == primeiro && digitos.charAt(13) - '0' == segundo;
    }

    private static int calcularDigito(String base, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (base.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
