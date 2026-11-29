package br.com.hotelaria.hotelaria.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.hotelaria.hotelaria.dto.ErroResponse;
import br.com.hotelaria.hotelaria.dto.MapaResponse;
import br.com.hotelaria.hotelaria.dto.ReservaResponse;
import br.com.hotelaria.hotelaria.service.MapaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Mapa temporal de reservas (issue #5). Datas em AAAA-MM-DD. */
@RestController
@RequestMapping("/api/mapa")
@Tag(name = "Mapa temporal")
@ApiResponse(responseCode = "400", description = "Parâmetro mal formatado", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
public class MapaController {

    private final MapaService mapa;

    public MapaController(MapaService mapa) {
        this.mapa = mapa;
    }

    /** Quartos do andar na noite {@code data}, com situação, reserva vigente, total de reservados e movimento do dia. */
    @GetMapping
    @Operation(summary = "Mapa do andar numa noite", description = """
        Quartos do andar na noite consultada, com situação (LIVRE ou RESERVADO), reserva vigente, total de \
        reservados, chegadas e saídas do dia.""")
    @ApiResponse(responseCode = "200", description = "Mapa do andar")
    @ApiResponse(responseCode = "404", description = "Andar inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "422", description = "Andar ou data ausente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public MapaResponse mapa(
            @Parameter(description = "Andar consultado") @RequestParam(required = false) Long andarId,
            @Parameter(description = "Noite consultada (AAAA-MM-DD)", example = "2026-12-10")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return mapa.mapa(andarId, data);
    }

    /** Reservas ativas que ocupam alguma noite de [inicio, fim), de um andar ou de todos. */
    @GetMapping("/reservas")
    @Operation(summary = "Reservas ativas no período", description = """
        Reservas confirmadas ou em andamento que ocupam alguma noite de [inicio, fim), de um andar ou de todos. \
        Alimenta a grade do mapa e o fluxo do dia.""")
    @ApiResponse(responseCode = "200", description = "Reservas no período")
    @ApiResponse(responseCode = "422", description = "Período ausente, inválido ou longo demais", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public List<ReservaResponse> reservasNoPeriodo(
            @Parameter(description = "Primeira noite (AAAA-MM-DD)", example = "2026-12-10")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @Parameter(description = "Dia seguinte à última noite (AAAA-MM-DD)", example = "2026-12-17")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @Parameter(description = "Filtra pelo andar") @RequestParam(required = false) Long andarId) {
        return mapa.reservasNoPeriodo(inicio, fim, andarId);
    }
}
