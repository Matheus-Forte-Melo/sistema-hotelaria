package br.com.hotelaria.hotelaria.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.com.hotelaria.hotelaria.dto.ReservaRequest;
import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Bloco;
import br.com.hotelaria.hotelaria.model.Quarto;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;
import br.com.hotelaria.hotelaria.service.ReservaService;

/** Contrato HTTP do mapa temporal e das reservas por período (issue #5). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser
class MapaControllerTest {

    private static final LocalDate DIA_10 = LocalDate.of(2026, 11, 10);
    private static final LocalDate DIA_12 = LocalDate.of(2026, 11, 12);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ReservaService reservas;

    @Autowired
    private BlocoRepository blocos;

    @Autowired
    private AndarRepository andares;

    @Autowired
    private QuartoRepository quartos;

    private Andar andar;
    private Quarto q101;

    @BeforeEach
    void setUp() {
        andar = andares.save(new Andar(blocos.save(new Bloco("M")), 7));
        LocalDate abertura = LocalDate.of(2026, 1, 1);
        q101 = quartos.save(new Quarto(andar, "701", "Standard", 2, new BigDecimal("180.00"), abertura));
        quartos.save(new Quarto(andar, "702", "Standard", 2, new BigDecimal("190.00"), abertura));
        reservas.criar(new ReservaRequest("Ana Souza", q101.getId(), DIA_10, DIA_12, 2, null));
    }

    @Test
    void mapaDevolveOsQuartosDoAndarComASituacaoDaNoite() throws Exception {
        mvc.perform(get("/api/mapa").param("andarId", andar.getId().toString()).param("data", "2026-11-11"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").value("2026-11-11"))
            .andExpect(jsonPath("$.andarNumero").value(7))
            .andExpect(jsonPath("$.totalQuartos").value(2))
            .andExpect(jsonPath("$.totalReservados").value(1))
            .andExpect(jsonPath("$.quartos[0].identificacao").value("701"))
            .andExpect(jsonPath("$.quartos[0].situacao").value("RESERVADO"))
            .andExpect(jsonPath("$.quartos[0].reserva.nomeHospede").value("Ana Souza"))
            .andExpect(jsonPath("$.quartos[1].situacao").value("LIVRE"))
            .andExpect(jsonPath("$.quartos[1].reserva").doesNotExist());
    }

    @Test
    void mapaInformaChegadasESaidasDaData() throws Exception {
        mvc.perform(get("/api/mapa").param("andarId", andar.getId().toString()).param("data", "2026-11-12"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalReservados").value(0))
            .andExpect(jsonPath("$.chegadas", hasSize(0)))
            .andExpect(jsonPath("$.saidas[0].nomeHospede").value("Ana Souza"));
    }

    @Test
    void recusasDoMapaSeguemOFormatoDaApi() throws Exception {
        mvc.perform(get("/api/mapa").param("andarId", "999999").param("data", "2026-11-11"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("Andar 999999 não encontrado"));
        mvc.perform(get("/api/mapa").param("andarId", andar.getId().toString()))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("Informe a data da noite consultada"));
        mvc.perform(get("/api/mapa").param("andarId", andar.getId().toString()).param("data", "11/11/2026"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void reservasDoPeriodoAlimentamAGrade() throws Exception {
        mvc.perform(get("/api/mapa/reservas").param("inicio", "2026-11-09").param("fim", "2026-11-16")
                .param("andarId", andar.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].quartoIdentificacao").value("701"))
            .andExpect(jsonPath("$[0].dataEntrada").value("2026-11-10"))
            .andExpect(jsonPath("$[0].situacao").value("CONFIRMADA"));
        mvc.perform(get("/api/mapa/reservas").param("inicio", "2026-11-12").param("fim", "2026-11-12"))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("O fim do período deve ser posterior ao início"));
    }
}
