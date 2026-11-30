package br.com.hotelaria.hotelaria.dto;

import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Formato das recusas da API, montado pelo {@code ApiExceptionHandler}. Serve de modelo na documentação do Swagger.
 */
@Schema(description = "Recusa da API, com o motivo exibido pela interface")
public record ErroResponse(
    @Schema(description = "Motivo da recusa", example = "Já existe um quarto com a identificação 101") String mensagem,
    @Schema(description = "Motivo de cada campo inválido. Aparece só em erros de validação (400)",
        example = "{\"capacidade\": \"A capacidade deve ser pelo menos 1\"}") Map<String, String> campos) {
}
