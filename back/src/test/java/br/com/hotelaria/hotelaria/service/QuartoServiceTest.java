package br.com.hotelaria.hotelaria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import br.com.hotelaria.hotelaria.dto.QuartoRequest;
import br.com.hotelaria.hotelaria.dto.QuartoResponse;
import br.com.hotelaria.hotelaria.exception.RecursoNaoEncontradoException;
import br.com.hotelaria.hotelaria.exception.RegraNegocioException;
import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Bloco;
import br.com.hotelaria.hotelaria.model.Quarto;
import br.com.hotelaria.hotelaria.model.Reserva;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;
import br.com.hotelaria.hotelaria.repository.ReservaRepository;

/** CRUD de quartos (issue #2, RF03, RF04 e entrega final) com H2 e os repositórios JPA reais. */
@DataJpaTest
@Import(QuartoService.class)
class QuartoServiceTest {

    @Autowired
    private QuartoService service;

    @Autowired
    private BlocoRepository blocos;

    @Autowired
    private AndarRepository andares;

    @Autowired
    private QuartoRepository quartos;

    @Autowired
    private ReservaRepository reservas;

    private Andar primeiro;
    private Andar segundo;

    @BeforeEach
    void setUp() {
        Bloco bloco = blocos.save(new Bloco("Principal"));
        primeiro = andares.save(new Andar(bloco, 1));
        segundo = andares.save(new Andar(bloco, 2));
    }

    private QuartoRequest pedido(Long andarId, String identificacao, int capacidade, String diaria) {
        return new QuartoRequest(andarId, identificacao, capacidade, new BigDecimal(diaria));
    }

    @Test
    void cadastraQuartoVinculadoAoAndarComCapacidadeEDiaria() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));

        assertThat(criado.id()).isNotNull();
        assertThat(criado.andarId()).isEqualTo(primeiro.getId());
        assertThat(criado.andarNumero()).isEqualTo(1);
        assertThat(criado.identificacao()).isEqualTo("101");
        assertThat(criado.capacidade()).isEqualTo(2);
        assertThat(criado.valorDiariaPadrao()).isEqualByComparingTo("180.00");

        Quarto gravado = quartos.findById(criado.id()).orElseThrow();
        assertThat(gravado.getAndar().getId()).isEqualTo(primeiro.getId());
        assertThat(gravado.getCapacidade()).isEqualTo(2);
    }

    @Test
    void cadastraNoMesmoAndarQuartosDeCapacidadesDiferentes() {
        service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));
        service.cadastrar(pedido(primeiro.getId(), "102", 4, "300.00"));

        assertThat(service.listar(primeiro.getId()))
            .extracting(QuartoResponse::identificacao, QuartoResponse::capacidade)
            .containsExactly(tuple("101", 2), tuple("102", 4));
    }

    @Test
    void removeEspacosDaIdentificacao() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "  103 ", 2, "180.00"));

        assertThat(criado.identificacao()).isEqualTo("103");
    }

    @Test
    void andarInexistenteEhRecusado() {
        assertThatThrownBy(() -> service.cadastrar(pedido(999_999L, "101", 2, "180.00")))
            .isInstanceOf(RecursoNaoEncontradoException.class)
            .hasMessage("Andar 999999 não encontrado");
    }

    @Test
    void identificacaoRepetidaNoHotelEhRecusadaSemDiferenciarMaiusculas() {
        service.cadastrar(pedido(primeiro.getId(), "10A", 2, "180.00"));

        assertThatThrownBy(() -> service.cadastrar(pedido(segundo.getId(), "10a", 4, "300.00")))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("Já existe um quarto com a identificação 10a");
        assertThat(quartos.count()).isEqualTo(1);
    }

    @Test
    void listaApenasOsQuartosDoAndarPedidoOuTodosOrdenadosPorAndar() {
        service.cadastrar(pedido(segundo.getId(), "201", 3, "250.00"));
        service.cadastrar(pedido(primeiro.getId(), "102", 4, "300.00"));
        service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));

        assertThat(service.listar(segundo.getId())).extracting(QuartoResponse::identificacao).containsExactly("201");
        assertThat(service.listar(null)).extracting(QuartoResponse::identificacao).containsExactly("101", "102", "201");
    }

    // Consultar, editar e excluir (CRUD completo exigido na entrega final)

    private static final LocalDate FUTURO = LocalDate.of(2099, 3, 10);

    private Reserva reservar(Long quartoId, int pessoas, LocalDate entrada, LocalDate saida) {
        Quarto quarto = quartos.findById(quartoId).orElseThrow();
        return reservas.saveAndFlush(new Reserva(quarto, "Ana", entrada, saida, pessoas, new BigDecimal("180.00")));
    }

    @Test
    void consultaUmQuartoPeloId() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));

        assertThat(service.consultar(criado.id())).isEqualTo(criado);
    }

    @Test
    void consultarQuartoInexistenteEhRecusado() {
        assertThatThrownBy(() -> service.consultar(999_999L))
            .isInstanceOf(RecursoNaoEncontradoException.class)
            .hasMessage("Quarto 999999 não encontrado");
    }

    @Test
    void editaAndarIdentificacaoCapacidadeEDiaria() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));

        QuartoResponse editado = service.editar(criado.id(), pedido(segundo.getId(), " 201 ", 3, "250.00"));

        assertThat(editado.id()).isEqualTo(criado.id());
        assertThat(editado.andarId()).isEqualTo(segundo.getId());
        assertThat(editado.andarNumero()).isEqualTo(2);
        assertThat(editado.identificacao()).isEqualTo("201");
        assertThat(editado.capacidade()).isEqualTo(3);
        assertThat(editado.valorDiariaPadrao()).isEqualByComparingTo("250.00");
        assertThat(service.listar(primeiro.getId())).isEmpty();
        assertThat(service.listar(segundo.getId())).extracting(QuartoResponse::identificacao).containsExactly("201");
    }

    @Test
    void editarMantendoAPropriaIdentificacaoComOutraCaixaEhPermitido() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "10a", 2, "180.00"));

        assertThat(service.editar(criado.id(), pedido(primeiro.getId(), "10A", 2, "190.00")).identificacao())
            .isEqualTo("10A");
    }

    @Test
    void editarParaIdentificacaoDeOutroQuartoEhRecusado() {
        service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));
        QuartoResponse outro = service.cadastrar(pedido(segundo.getId(), "201", 2, "180.00"));

        assertThatThrownBy(() -> service.editar(outro.id(), pedido(segundo.getId(), "101", 2, "180.00")))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("Já existe um quarto com a identificação 101");
    }

    @Test
    void editarQuartoOuAndarInexistenteEhRecusado() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));

        assertThatThrownBy(() -> service.editar(999_999L, pedido(primeiro.getId(), "101", 2, "180.00")))
            .isInstanceOf(RecursoNaoEncontradoException.class)
            .hasMessage("Quarto 999999 não encontrado");
        assertThatThrownBy(() -> service.editar(criado.id(), pedido(999_999L, "101", 2, "180.00")))
            .isInstanceOf(RecursoNaoEncontradoException.class)
            .hasMessage("Andar 999999 não encontrado");
    }

    @Test
    void capacidadeNaoPodeFicarAbaixoDoGrupoDeUmaReservaAtivaQueAindaNaoTerminou() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 4, "180.00"));
        reservar(criado.id(), 3, FUTURO, FUTURO.plusDays(2));

        assertThatThrownBy(() -> service.editar(criado.id(), pedido(primeiro.getId(), "101", 2, "180.00")))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("O quarto tem reserva ativa para 3 pessoas. A capacidade deve ser pelo menos 3");
        assertThat(service.editar(criado.id(), pedido(primeiro.getId(), "101", 3, "180.00")).capacidade()).isEqualTo(3);
    }

    @Test
    void reservasCanceladasOuJaEncerradasNaoLimitamACapacidade() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 4, "180.00"));
        Reserva cancelada = reservar(criado.id(), 4, FUTURO, FUTURO.plusDays(2));
        cancelada.cancelar(Instant.parse("2026-11-01T12:00:00Z"), "Desistência");
        reservas.saveAndFlush(cancelada);
        reservar(criado.id(), 4, LocalDate.of(2020, 1, 10), LocalDate.of(2020, 1, 12));

        assertThat(service.editar(criado.id(), pedido(primeiro.getId(), "101", 1, "180.00")).capacidade()).isEqualTo(1);
    }

    @Test
    void novaDiariaPadraoNaoAlteraADiariaAcordadaDasReservas() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));
        Reserva reserva = reservar(criado.id(), 2, FUTURO, FUTURO.plusDays(2));

        service.editar(criado.id(), pedido(primeiro.getId(), "101", 2, "300.00"));

        assertThat(reservas.findById(reserva.getId()).orElseThrow().getValorDiaria()).isEqualByComparingTo("180.00");
    }

    @Test
    void excluiQuartoSemReservas() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));

        service.excluir(criado.id());

        assertThat(quartos.findById(criado.id())).isEmpty();
        assertThat(service.listar(null)).isEmpty();
    }

    @Test
    void quartoComReservaMesmoCanceladaNaoPodeSerExcluido() {
        QuartoResponse criado = service.cadastrar(pedido(primeiro.getId(), "101", 2, "180.00"));
        Reserva reserva = reservar(criado.id(), 2, FUTURO, FUTURO.plusDays(2));
        reserva.cancelar(Instant.parse("2026-11-01T12:00:00Z"), "Desistência");
        reservas.saveAndFlush(reserva);

        assertThatThrownBy(() -> service.excluir(criado.id()))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("O quarto 101 tem reservas registradas e não pode ser excluído");
        assertThat(quartos.findById(criado.id())).isPresent();
    }

    @Test
    void excluirQuartoInexistenteEhRecusado() {
        assertThatThrownBy(() -> service.excluir(999_999L))
            .isInstanceOf(RecursoNaoEncontradoException.class)
            .hasMessage("Quarto 999999 não encontrado");
    }
}
