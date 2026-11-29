package br.com.hotelaria.hotelaria.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.hotelaria.hotelaria.dto.MapaResponse;
import br.com.hotelaria.hotelaria.dto.ReservaResponse;
import br.com.hotelaria.hotelaria.service.MapaService;

/** Mapa temporal de reservas (issue #5). Datas em AAAA-MM-DD. */
@RestController
@RequestMapping("/api/mapa")
public class MapaController {

    private final MapaService mapa;

    public MapaController(MapaService mapa) {
        this.mapa = mapa;
    }

    /** Quartos do andar na noite {@code data}, com situação, reserva vigente, total de reservados e movimento do dia. */
    @GetMapping
    public MapaResponse mapa(
            @RequestParam(required = false) Long andarId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return mapa.mapa(andarId, data);
    }

    /** Reservas ativas que ocupam alguma noite de [inicio, fim), de um andar ou de todos. */
    @GetMapping("/reservas")
    public List<ReservaResponse> reservasNoPeriodo(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Long andarId) {
        return mapa.reservasNoPeriodo(inicio, fim, andarId);
    }
}
