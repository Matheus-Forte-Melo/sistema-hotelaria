package br.com.hotelaria.hotelaria.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Bloco;
import br.com.hotelaria.hotelaria.model.Reserva;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;
import br.com.hotelaria.hotelaria.repository.ReservaRepository;

/** Contrato HTTP do CRUD de quartos e da busca de disponibilidade (issue #2 e entrega final). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser
class QuartoControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BlocoRepository blocos;

    @Autowired
    private AndarRepository andares;

    @Autowired
    private QuartoRepository quartos;

    @Autowired
    private ReservaRepository reservas;

    private Andar andar;

    @BeforeEach
    void setUp() {
        andar = andares.save(new Andar(blocos.save(new Bloco("Teste")), 7));
    }

    private ResultActions cadastrar(String identificacao, int capacidade, String diaria) throws Exception {
        return mvc.perform(post("/api/quartos").with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"andarId": %d, "identificacao": "%s", "capacidade": %d, "valorDiariaPadrao": %s}
                """.formatted(andar.getId(), identificacao, capacidade, diaria)));
    }

    private ResultActions buscar(String entrada, String saida, String pessoas) throws Exception {
        return mvc.perform(get("/api/quartos/disponiveis")
            .param("entrada", entrada).param("saida", saida).param("pessoas", pessoas));
    }

    @Test
    void cadastraQuartoEDevolveLocalizacaoEAndar() throws Exception {
        cadastrar("701", 2, "180.00")
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.andarId").value(andar.getId()))
            .andExpect(jsonPath("$.andarNumero").value(7))
            .andExpect(jsonPath("$.identificacao").value("701"))
            .andExpect(jsonPath("$.capacidade").value(2))
            .andExpect(jsonPath("$.valorDiariaPadrao").value(180.0));
    }

    @Test
    void camposAusentesOuInvalidosDevolvem400ComOMotivoDeCadaCampo() throws Exception {
        mvc.perform(post("/api/quartos").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"identificacao\": \" \", \"capacidade\": 0, \"valorDiariaPadrao\": -1}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.campos.andarId").value("Informe o andar"))
            .andExpect(jsonPath("$.campos.identificacao").value("Informe a identificação do quarto"))
            .andExpect(jsonPath("$.campos.capacidade").value("A capacidade deve ser pelo menos 1"))
            .andExpect(jsonPath("$.campos.valorDiariaPadrao").value("A diária não pode ser negativa"));
    }

    @Test
    void andarInexistenteDevolve404() throws Exception {
        mvc.perform(post("/api/quartos").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"andarId\": 999999, \"identificacao\": \"X1\", \"capacidade\": 2, \"valorDiariaPadrao\": 100}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("Andar 999999 não encontrado"));
    }

    @Test
    void identificacaoRepetidaDevolve422() throws Exception {
        cadastrar("701", 2, "180.00").andExpect(status().isCreated());

        cadastrar("701", 4, "300.00")
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("Já existe um quarto com a identificação 701"));
    }

    @Test
    void listaOsQuartosDoAndar() throws Exception {
        cadastrar("702", 4, "300.00");
        cadastrar("701", 2, "180.00");

        mvc.perform(get("/api/quartos").param("andarId", andar.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].identificacao").value("701"))
            .andExpect(jsonPath("$[1].identificacao").value("702"));
    }

    /** Cenário da issue: 101 de duas vagas, 102 de quatro e reserva vigente no 102 de 10 a 12. */
    @Test
    void cenarioDaIssueBuscaTresVagasConsiderandoReservasVigentes() throws Exception {
        cadastrar("701", 2, "180.00");
        cadastrar("702", 4, "300.00");
        buscar("2026-11-11", "2026-11-13", "3")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].identificacao").value("702"))
            .andExpect(jsonPath("$[0].andarNumero").value(7))
            .andExpect(jsonPath("$[0].capacidade").value(4))
            .andExpect(jsonPath("$[0].valorDiariaPadrao").value(300.0));

        Reserva ana = reservas.save(new Reserva(quartos.findByAndarIdOrderByIdentificacao(andar.getId()).get(1),
            "Ana", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12), 2, new BigDecimal("300.00")));

        buscar("2026-11-11", "2026-11-13", "3").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        buscar("2026-11-12", "2026-11-14", "3").andExpect(jsonPath("$[0].identificacao").value("702"));

        ana.cancelar(Instant.parse("2026-11-01T12:00:00Z"), "Desistência");
        reservas.saveAndFlush(ana);

        buscar("2026-11-11", "2026-11-13", "3").andExpect(jsonPath("$[0].identificacao").value("702"));
    }

    @Test
    void periodoInvalidoDevolve422OrientandoACorrecao() throws Exception {
        buscar("2026-11-13", "2026-11-11", "2")
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("A data de saída deve ser posterior à data de entrada"));
    }

    @Test
    void menosDeUmaPessoaDevolve422() throws Exception {
        buscar("2026-11-11", "2026-11-13", "0")
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("A quantidade de pessoas deve ser pelo menos 1"));
    }

    @Test
    void parametrosAusentesDevolvem422ComOrientacao() throws Exception {
        mvc.perform(get("/api/quartos/disponiveis"))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("Informe as datas de entrada e de saída"));
    }

    @Test
    void dataForaDoFormatoDevolve400() throws Exception {
        buscar("11/11/2026", "2026-11-13", "2")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Parâmetro entrada inválido. Datas devem usar o formato AAAA-MM-DD."));
    }

    private long idCriado(ResultActions criado) throws Exception {
        Number id = JsonPath.read(criado.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private ResultActions editar(long id, String identificacao, int capacidade, String diaria) throws Exception {
        return mvc.perform(put("/api/quartos/" + id).with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"andarId": %d, "identificacao": "%s", "capacidade": %d, "valorDiariaPadrao": %s}
                """.formatted(andar.getId(), identificacao, capacidade, diaria)));
    }

    @Test
    void consultaUmQuartoPeloId() throws Exception {
        long id = idCriado(cadastrar("701", 2, "180.00"));

        mvc.perform(get("/api/quartos/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.identificacao").value("701"))
            .andExpect(jsonPath("$.andarNumero").value(7));
    }

    @Test
    void quartoInexistenteDevolve404NaConsultaEdicaoEExclusao() throws Exception {
        mvc.perform(get("/api/quartos/999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("Quarto 999999 não encontrado"));
        editar(999_999L, "701", 2, "180.00").andExpect(status().isNotFound());
        mvc.perform(delete("/api/quartos/999999").with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void editaOQuartoEDevolveOsDadosNovos() throws Exception {
        long id = idCriado(cadastrar("701", 2, "180.00"));

        editar(id, "701B", 3, "210.50")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.identificacao").value("701B"))
            .andExpect(jsonPath("$.capacidade").value(3))
            .andExpect(jsonPath("$.valorDiariaPadrao").value(210.5));
    }

    @Test
    void edicaoValidaOsCamposComoOCadastro() throws Exception {
        long id = idCriado(cadastrar("701", 2, "180.00"));

        mvc.perform(put("/api/quartos/" + id).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"andarId\": %d, \"identificacao\": \"\", \"capacidade\": 0, \"valorDiariaPadrao\": 1.234}"
                    .formatted(andar.getId())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.campos.identificacao").value("Informe a identificação do quarto"))
            .andExpect(jsonPath("$.campos.capacidade").value("A capacidade deve ser pelo menos 1"))
            .andExpect(jsonPath("$.campos.valorDiariaPadrao").value("A diária deve ter no máximo 2 casas decimais"));
    }

    @Test
    void capacidadeAbaixoDeUmaReservaAtivaDevolve422() throws Exception {
        long id = idCriado(cadastrar("701", 4, "180.00"));
        reservas.save(new Reserva(quartos.findById(id).orElseThrow(), "Ana",
            LocalDate.of(2099, 3, 10), LocalDate.of(2099, 3, 12), 3, new BigDecimal("180.00")));

        editar(id, "701", 2, "180.00")
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("O quarto tem reserva ativa para 3 pessoas. A capacidade deve ser pelo menos 3"));
    }

    @Test
    void excluiQuartoSemReservasEDevolve204() throws Exception {
        long id = idCriado(cadastrar("701", 2, "180.00"));

        mvc.perform(delete("/api/quartos/" + id).with(csrf()))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));
        mvc.perform(get("/api/quartos/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void quartoComReservasNaoEhExcluidoEDevolve422() throws Exception {
        long id = idCriado(cadastrar("701", 2, "180.00"));
        reservas.save(new Reserva(quartos.findById(id).orElseThrow(), "Ana",
            LocalDate.of(2099, 3, 10), LocalDate.of(2099, 3, 12), 2, new BigDecimal("180.00")));

        mvc.perform(delete("/api/quartos/" + id).with(csrf()))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.mensagem").value("O quarto 701 tem reservas registradas e não pode ser excluído"));
    }
}
