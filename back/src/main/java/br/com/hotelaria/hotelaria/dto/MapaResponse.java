package br.com.hotelaria.hotelaria.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Mapa temporal de um andar na noite consultada (issue #5): todos os quartos do andar com a situação,
 * a reserva que ocupa cada um, o total de reservados e o movimento do dia (quem chega e quem sai na data).
 */
public record MapaResponse(
    LocalDate data,
    Long andarId,
    int andarNumero,
    int totalQuartos,
    int totalReservados,
    List<QuartoNoMapa> quartos,
    List<ReservaResponse> chegadas,
    List<ReservaResponse> saidas) {

    public enum SituacaoNoMapa { LIVRE, RESERVADO }

    /** Quarto na noite consultada. {@code reserva} é nula quando o quarto está livre. */
    public record QuartoNoMapa(
        Long quartoId,
        String identificacao,
        int capacidade,
        BigDecimal valorDiariaPadrao,
        SituacaoNoMapa situacao,
        ReservaResponse reserva) {
    }
}
