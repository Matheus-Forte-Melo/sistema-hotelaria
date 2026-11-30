package br.com.hotelaria.hotelaria.config;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Documentação da API exigida na entrega final: Swagger UI em /swagger-ui.html e contrato OpenAPI, sem login. */
@SpringBootTest
@AutoConfigureMockMvc
class DocumentacaoApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void swaggerUiHtmlLevaAInterfaceDoSwagger() throws Exception {
        mvc.perform(get("/swagger-ui.html"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", containsString("/swagger-ui/index.html")));
        mvc.perform(get("/swagger-ui/index.html"))
            .andExpect(status().isOk());
    }

    @Test
    void contratoOpenApiMapeiaEndpointsVerbosEModelos() throws Exception {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("Pernoite API"))
            .andExpect(jsonPath("$.paths['/api/quartos'].get").exists())
            .andExpect(jsonPath("$.paths['/api/quartos'].post").exists())
            .andExpect(jsonPath("$.paths['/api/quartos/{id}'].get").exists())
            .andExpect(jsonPath("$.paths['/api/quartos/{id}'].put").exists())
            .andExpect(jsonPath("$.paths['/api/quartos/{id}'].delete").exists())
            .andExpect(jsonPath("$.paths['/api/quartos/disponiveis'].get").exists())
            .andExpect(jsonPath("$.paths['/api/reservas'].get").exists())
            .andExpect(jsonPath("$.paths['/api/reservas'].post").exists())
            .andExpect(jsonPath("$.paths['/api/reservas/{id}'].get").exists())
            .andExpect(jsonPath("$.paths['/api/reservas/{id}'].put").exists())
            .andExpect(jsonPath("$.paths['/api/reservas/{id}/cancelamento'].post").exists())
            .andExpect(jsonPath("$.paths['/api/mapa'].get").exists())
            .andExpect(jsonPath("$.paths['/api/mapa/reservas'].get").exists())
            .andExpect(jsonPath("$.paths['/api/health'].get").exists())
            .andExpect(jsonPath("$.components.schemas.QuartoRequest").exists())
            .andExpect(jsonPath("$.components.schemas.QuartoResponse").exists())
            .andExpect(jsonPath("$.components.schemas.ReservaRequest").exists())
            .andExpect(jsonPath("$.components.schemas.ReservaResponse").exists())
            .andExpect(jsonPath("$.components.schemas.MapaResponse").exists());
    }

    @Test
    void endpointsTemDescricaoEAgrupamentoPorRecurso() throws Exception {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(jsonPath("$.paths['/api/quartos/{id}'].delete.tags[0]").value("Quartos"))
            .andExpect(jsonPath("$.paths['/api/quartos/{id}'].delete.summary").isNotEmpty())
            .andExpect(jsonPath("$.paths['/api/quartos/{id}'].delete.responses['204']").exists())
            .andExpect(jsonPath("$.paths['/api/quartos/{id}'].delete.responses['422']").exists())
            .andExpect(jsonPath("$.paths['/api/reservas'].post.tags[0]").value("Reservas"))
            .andExpect(jsonPath("$.paths['/api/reservas'].post.responses['409']").exists())
            .andExpect(jsonPath("$.paths['/api/mapa'].get.tags[0]").value("Mapa temporal"));
    }
}
