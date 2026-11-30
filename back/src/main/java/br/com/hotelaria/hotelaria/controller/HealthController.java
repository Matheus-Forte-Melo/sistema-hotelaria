package br.com.hotelaria.hotelaria.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/health")
@Tag(name = "Saúde")
public class HealthController {

    @GetMapping
    @Operation(summary = "Verificar a API", description = "Confirma que a API responde. Não consulta o banco.")
    public Map<String, String> health() {
        return Map.of(
            "status", "UP",
            "message", "API Funcional! :3"
        );
    }
}