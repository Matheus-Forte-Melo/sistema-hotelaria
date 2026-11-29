package br.com.hotelaria.hotelaria.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Dados para cadastrar ou editar um quarto de um andar (RF04). */
public record QuartoRequest(
    @Schema(description = "Andar do quarto", example = "1")
    @NotNull(message = "Informe o andar") Long andarId,
    @Schema(description = "Identificação única no hotel, sem diferenciar maiúsculas", example = "101")
    @NotBlank(message = "Informe a identificação do quarto")
    @Size(max = 10, message = "A identificação deve ter até 10 caracteres") String identificacao,
    @Schema(description = "Máximo de pessoas", example = "2")
    @NotNull(message = "Informe a capacidade")
    @Positive(message = "A capacidade deve ser pelo menos 1") Integer capacidade,
    @Schema(description = "Diária sugerida para reservas novas, em reais", example = "180.00")
    @NotNull(message = "Informe a diária padrão")
    @DecimalMin(value = "0.00", message = "A diária não pode ser negativa")
    @Digits(integer = 8, fraction = 2, message = "A diária deve ter no máximo 2 casas decimais") BigDecimal valorDiariaPadrao) {
}
