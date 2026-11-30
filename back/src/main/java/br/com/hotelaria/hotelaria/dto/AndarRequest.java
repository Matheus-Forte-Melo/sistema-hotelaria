package br.com.hotelaria.hotelaria.dto;

import jakarta.validation.constraints.NotNull;

/** Dados para cadastrar um andar pelo número (RF03 / issue #1). */
public record AndarRequest(
    @NotNull(message = "Informe o número do andar") Integer numero) {
}