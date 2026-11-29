package br.com.hotelaria.hotelaria.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.hotelaria.hotelaria.dto.ErroResponse;
import br.com.hotelaria.hotelaria.dto.QuartoRequest;
import br.com.hotelaria.hotelaria.dto.QuartoResponse;
import br.com.hotelaria.hotelaria.service.DisponibilidadeService;
import br.com.hotelaria.hotelaria.service.QuartoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * CRUD de quartos e busca de disponibilidade (issue #2 e entrega final). Datas no formato AAAA-MM-DD, com saída
 * exclusiva. Recusas devolvem {@code {"mensagem": ...}}: 400 para campos ausentes ou mal formatados,
 * 404 para quarto ou andar inexistente e 422 para as demais regras (identificação repetida, período inválido,
 * menos de uma pessoa, capacidade abaixo de uma reserva ativa, quarto com reservas na exclusão).
 */
@RestController
@RequestMapping("/api/quartos")
@Tag(name = "Quartos")
@ApiResponse(responseCode = "400", description = "Campos ausentes ou mal formatados",
    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
public class QuartoController {

    private final QuartoService quartos;
    private final DisponibilidadeService disponibilidade;

    public QuartoController(QuartoService quartos, DisponibilidadeService disponibilidade) {
        this.quartos = quartos;
        this.disponibilidade = disponibilidade;
    }

    @PostMapping
    @Operation(summary = "Cadastrar quarto", description = "Cadastra um quarto num andar. A identificação é única no hotel.")
    @ApiResponse(responseCode = "201", description = "Quarto cadastrado; o cabeçalho Location aponta para ele")
    @ApiResponse(responseCode = "404", description = "Andar inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "422", description = "Identificação repetida", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public ResponseEntity<QuartoResponse> cadastrar(@Valid @RequestBody QuartoRequest pedido) {
        QuartoResponse criado = quartos.cadastrar(pedido);
        return ResponseEntity.created(URI.create("/api/quartos/" + criado.id())).body(criado);
    }

    @GetMapping
    @Operation(summary = "Listar quartos", description = "Quartos de um andar ou, sem andarId, de todo o hotel, ordenados por andar e identificação.")
    @ApiResponse(responseCode = "200", description = "Lista de quartos")
    public List<QuartoResponse> listar(@Parameter(description = "Filtra pelo andar") @RequestParam(required = false) Long andarId) {
        return quartos.listar(andarId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar quarto")
    @ApiResponse(responseCode = "200", description = "Quarto encontrado")
    @ApiResponse(responseCode = "404", description = "Quarto inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public QuartoResponse consultar(@PathVariable Long id) {
        return quartos.consultar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar quarto", description = """
        Altera andar, identificação, capacidade e diária padrão. A capacidade não pode ficar abaixo do grupo de uma \
        reserva ativa que ainda não terminou. A nova diária vale só para reservas novas.""")
    @ApiResponse(responseCode = "200", description = "Quarto alterado")
    @ApiResponse(responseCode = "404", description = "Quarto ou andar inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "422", description = "Identificação repetida ou capacidade abaixo de uma reserva ativa",
        content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public QuartoResponse editar(@PathVariable Long id, @Valid @RequestBody QuartoRequest pedido) {
        return quartos.editar(id, pedido);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir quarto", description = """
        Exclui um quarto sem reservas. Um quarto com reservas, mesmo canceladas, não pode ser excluído, \
        porque as reservas continuam consultáveis.""")
    @ApiResponse(responseCode = "204", description = "Quarto excluído")
    @ApiResponse(responseCode = "404", description = "Quarto inexistente", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    @ApiResponse(responseCode = "422", description = "Quarto com reservas registradas", content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        quartos.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/disponiveis")
    @Operation(summary = "Buscar quartos disponíveis", description = """
        Quartos que comportam o grupo e não têm reserva confirmada ou em andamento em nenhuma noite de \
        [entrada, saída). Reservas canceladas não bloqueiam.""")
    @ApiResponse(responseCode = "200", description = "Quartos livres no período")
    @ApiResponse(responseCode = "422", description = "Datas ausentes, período inválido ou menos de uma pessoa",
        content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    public List<QuartoResponse> disponiveis(
            @Parameter(description = "Data de entrada (AAAA-MM-DD)", example = "2026-12-10")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entrada,
            @Parameter(description = "Data de saída, exclusiva (AAAA-MM-DD)", example = "2026-12-12")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate saida,
            @Parameter(description = "Quantidade de pessoas", example = "2") @RequestParam(required = false) Integer pessoas,
            @Parameter(description = "Reserva em edição, que não deve tirar o próprio quarto da lista")
            @RequestParam(required = false) Long ignorarReserva) {
        return disponibilidade.buscar(entrada, saida, pessoas, ignorarReserva);
    }
}
