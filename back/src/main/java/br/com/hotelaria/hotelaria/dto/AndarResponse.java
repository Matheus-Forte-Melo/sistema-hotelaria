package br.com.hotelaria.hotelaria.dto;

import br.com.hotelaria.hotelaria.model.Andar;

/** Representação de andar na API: identificador e número (issue #1). */
public record AndarResponse(
    Long id,
    Integer numero) {

    public static AndarResponse de(Andar andar) {
        return new AndarResponse(andar.getId(), andar.getNumero());
    }
}