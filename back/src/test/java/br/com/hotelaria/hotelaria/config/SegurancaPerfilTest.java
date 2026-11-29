package br.com.hotelaria.hotelaria.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Sem tela de login no escopo atual, o perfil dev libera a API para o frontend de desenvolvimento.
 * Fora dele (produção), a API continua exigindo autenticação.
 */
class SegurancaPerfilTest {

    @Nested
    @SpringBootTest(properties = { "app.h2.tcp-port=9199", "app.seed.enabled=false" })
    @AutoConfigureMockMvc
    @ActiveProfiles("dev")
    class PerfilDev {

        @Autowired
        private MockMvc mvc;

        @Test
        void apiRespondeSemUsuario() throws Exception {
            mvc.perform(get("/api/quartos")).andExpect(status().isOk());
        }

        @Test
        void escritaNaoExigeTokenCsrf() throws Exception {
            // Corpo inválido: a validação responde, e não o filtro de segurança.
            mvc.perform(post("/api/quartos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    class PerfilPadrao {

        @Autowired
        private MockMvc mvc;

        @Test
        void apiExigeAutenticacao() throws Exception {
            mvc.perform(get("/api/quartos")).andExpect(status().isForbidden());
        }

        @Test
        void healthContinuaLiberado() throws Exception {
            mvc.perform(get("/api/health")).andExpect(status().isOk());
        }
    }
}
