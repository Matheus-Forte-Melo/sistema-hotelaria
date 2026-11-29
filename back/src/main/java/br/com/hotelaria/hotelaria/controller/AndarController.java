package br.com.hotelaria.hotelaria.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.hotelaria.hotelaria.dto.AndarRequest;
import br.com.hotelaria.hotelaria.dto.AndarResponse;
import br.com.hotelaria.hotelaria.service.AndarService;
import jakarta.validation.Valid;

/** Cadastro e listagem de andares (RF03 / issue #1). */
@RestController
@RequestMapping("/api/andares")
public class AndarController {

    private final AndarService service;

    public AndarController(AndarService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AndarResponse> cadastrar(@Valid @RequestBody AndarRequest pedido) {
        AndarResponse criado = service.cadastrar(pedido);
        return ResponseEntity.created(URI.create("/api/andares/" + criado.id())).body(criado);
    }

    @GetMapping
    public List<AndarResponse> listar() {
        return service.listarOrdenados();
    }
}