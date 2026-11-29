package br.com.hotelaria.hotelaria.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.hotelaria.hotelaria.dto.CancelamentoRequest;
import br.com.hotelaria.hotelaria.dto.ErroResponse;
import br.com.hotelaria.hotelaria.dto.ReservaRequest;
import br.com.hotelaria.hotelaria.dto.ReservaResponse;
import br.com.hotelaria.hotelaria.service.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Criação, edição, busca, consulta e cancelamento de reservas. Recusas devolvem {@code {"mensagem": ...}}: 400 para campos ausentes,
 * 404 para quarto ou reserva inexistente, 409 para conflito de período e 422 para as demais regras.
 */
@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas")
@ApiResponse(responseCode = "400", description = "Campos ausentes ou mal formatados", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
public class ReservaController {

    private final ReservaService service;

    public ReservaController(ReservaService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Criar reserva", description = """
        Reserva um quarto para o período e o grupo. Sem valorDiaria, usa a diária padrão do quarto. \
        A saída é exclusiva: uma reserva de 10 a 12 ocupa as noites de 10 e 11.""")
    @ApiResponse(responseCode = "201", description = "Reserva criada; o cabeçalho Location aponta para ela")
    @ApiResponse(responseCode = "404", description = "Quarto inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "409", description = "O quarto já está reservado em alguma noite do período", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "422", description = "Período inválido ou grupo acima da capacidade", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public ResponseEntity<ReservaResponse> criar(@Valid @RequestBody ReservaRequest pedido) {
        ReservaResponse criada = service.criar(pedido);
        return ResponseEntity.created(URI.create("/api/reservas/" + criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar reserva", description = """
        Altera hóspede, quarto, período, grupo e diária de uma reserva confirmada. Sem valorDiaria, mantém a \
        diária já combinada.""")
    @ApiResponse(responseCode = "200", description = "Reserva alterada")
    @ApiResponse(responseCode = "404", description = "Reserva ou quarto inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflito de período ou edição simultânea", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "422", description = "Reserva cancelada, período inválido ou grupo acima da capacidade", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public ReservaResponse editar(@PathVariable Long id, @Valid @RequestBody ReservaRequest pedido) {
        return service.editar(id, pedido);
    }

    /** Busca pelo nome de referência, por trecho e sem diferenciar maiúsculas. Inclui as canceladas. */
    @GetMapping
    @Operation(summary = "Buscar reservas pelo nome", description = "Reservas cujo nome de referência começa pelo termo, sem diferenciar maiúsculas. Inclui as canceladas.")
    @ApiResponse(responseCode = "200", description = "Reservas encontradas")
    @ApiResponse(responseCode = "422", description = "Nome não informado", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public List<ReservaResponse> buscarPorNome(
            @Parameter(description = "Início do nome de referência", example = "Mar") @RequestParam(required = false) String nome) {
        return service.buscarPorNome(nome);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar reserva", description = "Detalhes da reserva, inclusive diárias e valor previsto.")
    @ApiResponse(responseCode = "200", description = "Reserva encontrada")
    @ApiResponse(responseCode = "404", description = "Reserva inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public ReservaResponse consultar(@PathVariable Long id) {
        return service.consultar(id);
    }

    /** Cancela e devolve a reserva preservada com situação CANCELADA. O corpo, com o motivo, é opcional. */
    @PostMapping("/{id}/cancelamento")
    @Operation(summary = "Cancelar reserva", description = """
        Cancela a reserva e libera o período. A reserva continua consultável com a situação CANCELADA, por isso \
        o cancelamento é um POST, e não um DELETE. O corpo, com o motivo, é opcional.""")
    @ApiResponse(responseCode = "200", description = "Reserva cancelada")
    @ApiResponse(responseCode = "404", description = "Reserva inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "422", description = "Reserva já cancelada ou encerrada", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public ReservaResponse cancelar(@PathVariable Long id,
            @Valid @RequestBody(required = false) CancelamentoRequest pedido) {
        return service.cancelar(id, pedido == null ? null : pedido.motivo());
    }
}
