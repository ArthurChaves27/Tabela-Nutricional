package com.NexGen.nutriiftm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OpenCnpjService {

    private static final Logger logger = LoggerFactory.getLogger(OpenCnpjService.class);
    private static final String API_BASE_URL = "https://api.opencnpj.org/";
    private static final String SITUACAO_ATIVA = "ativa";
    private static final String NATUREZA_JURIDICA_COOPERATIVA = "2143";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private final ObjectMapper objectMapper;

    public OpenCnpjService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public DadosCooperativa consultar(String cnpj) {
        String cnpjNormalizado = CnpjValidator.normalizar(cnpj);
        if (!CnpjValidator.valido(cnpjNormalizado)) {
            throw new IllegalArgumentException("CNPJ inválido.");
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(API_BASE_URL + cnpjNormalizado))
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                throw new EmpresaNaoEncontradaException();
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                logger.warn("OpenCNPJ respondeu com status HTTP {}", response.statusCode());
                throw new ConsultaCnpjIndisponivelException();
            }
            JsonNode dados = objectMapper.readTree(response.body());
            if (dados == null || !dados.isObject()) {
                logger.warn("A OpenCNPJ retornou uma resposta sem objeto JSON.");
                throw new ConsultaCnpjIndisponivelException();
            }
            validarElegibilidade(dados);
            return mapearDados(dados);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("Consulta à OpenCNPJ foi interrompida.");
            throw new ConsultaCnpjIndisponivelException();
        } catch (IOException e) {
            logger.warn("Falha ao consultar ou interpretar a resposta da OpenCNPJ.", e);
            throw new ConsultaCnpjIndisponivelException();
        }
    }

    private DadosCooperativa mapearDados(JsonNode dados) {
        String nome = primeiroNaoVazio(dados, "nome_fantasia", "razao_social");
        String endereco = Arrays.stream(new String[] {
                valor(dados, "tipo_logradouro"),
                valor(dados, "logradouro"),
                valor(dados, "numero"),
                valor(dados, "complemento"),
                valor(dados, "bairro"),
                valor(dados, "cep")
        }).filter(valor -> !valor.isBlank()).reduce((a, b) -> a + ", " + b).orElse("");
        String cidade = primeiroNaoVazio(dados, "municipio", "nome_cidade_exterior");
        String estado = valor(dados, "uf");
        if (!estado.isBlank()) {
            cidade = cidade.isBlank() ? estado : cidade + " - " + estado;
        }

        if (nome.isBlank()) {
            logger.warn("A OpenCNPJ retornou dados sem nome empresarial.");
            throw new ConsultaCnpjIndisponivelException();
        }
        return new DadosCooperativa(nome, endereco, cidade, telefone(dados));
    }

    static void validarElegibilidade(JsonNode dados) {
        String situacao = valor(dados, "situacao_cadastral");
        if (!SITUACAO_ATIVA.equalsIgnoreCase(situacao)) {
            throw new CnpjNaoElegivelException("O CNPJ precisa estar com situação cadastral ATIVA.");
        }

        String naturezaJuridica = valor(dados, "codigo_natureza_juridica").replaceAll("\\D", "");
        if (!NATUREZA_JURIDICA_COOPERATIVA.equals(naturezaJuridica)) {
            throw new CnpjNaoElegivelException(
                    "A natureza jurídica do CNPJ precisa ser 214-3 (Cooperativa).");
        }
    }

    private String telefone(JsonNode dados) {
        JsonNode telefones = dados.path("telefones");
        if (!telefones.isArray() || telefones.isEmpty()) {
            return "";
        }
        JsonNode primeiroTelefone = telefones.get(0);
        String ddd = valor(primeiroTelefone, "ddd");
        String numero = valor(primeiroTelefone, "numero");
        return ddd.isBlank() ? numero : numero.isBlank() ? ddd : "(" + ddd + ") " + numero;
    }

    private String primeiroNaoVazio(JsonNode dados, String... campos) {
        for (String campo : campos) {
            String valor = valor(dados, campo);
            if (!valor.isBlank()) {
                return valor;
            }
        }
        return "";
    }

    private static String valor(JsonNode dados, String campo) {
        JsonNode valor = dados.path(campo);
        return valor.isMissingNode() || valor.isNull() ? "" : valor.asText("").trim();
    }

    public record DadosCooperativa(String nome, String endereco, String cidade, String telefone) {
    }

    public static class CnpjNaoElegivelException extends RuntimeException {
        public CnpjNaoElegivelException(String message) {
            super(message);
        }
    }

    public static class EmpresaNaoEncontradaException extends RuntimeException {
    }

    public static class ConsultaCnpjIndisponivelException extends RuntimeException {
    }
}
