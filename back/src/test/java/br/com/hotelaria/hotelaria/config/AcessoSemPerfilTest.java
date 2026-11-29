package br.com.hotelaria.hotelaria.config;

import static org.assertj.core.api.Assertions.assertThat;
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

import br.com.hotelaria.hotelaria.repository.QuartoRepository;
import br.com.hotelaria.hotelaria.repository.ReservaRepository;

/**
 * Projeto acadêmico sem tela de login: a API e o seed funcionam com ou sem o perfil dev.
 * Os testes desligam o seed em src/test/resources/application.properties; aqui ele é religado onde importa.
 */
class AcessoSemPerfilTest {

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    class SemPerfil {

        @Autowired
        private MockMvc mvc;

        @Test
        void apiRespondeSemUsuario() throws Exception {
            mvc.perform(get("/api/quartos")).andExpect(status().isOk());
        }

        @Test
        void escritaNaoExigeTokenCsrf() throws Exception {
            // Corpo inválido: quem responde é a validação, e não o filtro de segurança.
            mvc.perform(post("/api/quartos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        }

        @Test
        void healthContinuaLiberado() throws Exception {
            mvc.perform(get("/api/health")).andExpect(status().isOk());
        }
    }

    @Nested
    @SpringBootTest(properties = { "app.h2.tcp-port=9199" })
    @AutoConfigureMockMvc
    @ActiveProfiles("dev")
    class PerfilDev {

        @Autowired
        private MockMvc mvc;

        @Test
        void apiRespondeSemUsuario() throws Exception {
            mvc.perform(get("/api/quartos")).andExpect(status().isOk());
        }
    }

    @Nested
    @SpringBootTest(properties = { "app.seed.enabled=true" })
    class SeedSemPerfil {

        @Autowired
        private QuartoRepository quartos;

        @Autowired
        private ReservaRepository reservas;

        @Test
        void seedRodaNoStartupMesmoSemOPerfilDev() {
            assertThat(quartos.count()).isEqualTo(10);
            assertThat(reservas.count()).isEqualTo(14);
        }
    }
}
