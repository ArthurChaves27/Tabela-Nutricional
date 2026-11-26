package com.NexGen.nutriiftm.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CooperativaForm {

    @NotBlank(message = "Informe o nome da cooperativa.")
    @Size(max = 255, message = "O nome deve ter até 255 caracteres.")
    private String cooNome;

    @NotBlank(message = "Informe o CNPJ.")
    @Size(max = 18, message = "O CNPJ deve ter até 18 caracteres.")
    private String cooCNPJ;

    @NotBlank(message = "Informe o endereço.")
    @Size(max = 255, message = "O endereço deve ter até 255 caracteres.")
    private String cooEndereco;

    @NotBlank(message = "Informe a cidade.")
    @Size(max = 255, message = "A cidade deve ter até 255 caracteres.")
    private String cooCidade;

    @Size(max = 30, message = "O telefone deve ter até 30 caracteres.")
    private String cooTelefone;
}
