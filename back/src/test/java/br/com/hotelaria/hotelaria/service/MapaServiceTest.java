package br.com.hotelaria.hotelaria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import br.com.hotelaria.hotelaria.dto.MapaResponse;
import br.com.hotelaria.hotelaria.dto.MapaResponse.QuartoNoMapa;
import br.com.hotelaria.hotelaria.dto.MapaResponse.SituacaoNoMapa;
import br.com.hotelaria.hotelaria.dto.ReservaRequest;
import br.com.hotelaria.hotelaria.dto.ReservaResponse;
import br.com.hotelaria.hotelaria.exception.RecursoNaoEncontradoException;
import br.com.hotelaria.hotelaria.exception.RegraNegocioException;
import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Bloco;
import br.com.hotelaria.hotelaria.model.Quarto;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;

/** Mapa temporal por andar e data e reservas por período (issue #5), com H2 e os repositórios JPA. */
@DataJpaTest
@Import({ MapaService.class, ReservaService.class })
class MapaServiceTest {

    private static final LocalDate DIA_10 = LocalDate.of(2026, 11, 10);
    private static final LocalDate DIA_11 = DIA_10.plusDays(1);
    private static final LocalDate DIA_12 = DIA_10.plusDays(2);
    private static final LocalDate DIA_13 = DIA_10.plusDays(3);
    private static final LocalDate DIA_14 = DIA_10.plusDays(4);

    @Autowired
    private MapaService mapa;

    @Autowired
    private ReservaService reservas;

    @Autowired
    private BlocoRepository blocos;

    @Autowired
    private AndarRepository andares;

    @Autowired
    private QuartoRepository quartos;

    private Andar primeiro;
    private Andar segundo;
    private Quarto q101;
    private Quarto q102;
    private Quarto q201;

    @BeforeEach
    void setUp() {
        Bloco bloco = blocos.save(new Bloco("Principal"));
        primeiro = andares.save(new Andar(bloco, 1));
        segundo = andares.save(new Andar(bloco, 2));
        LocalDate abertura = LocalDate.of(2026, 1, 1);
        q101 = quartos.save(new Quarto(primeiro, "101", "Standard", 2, new BigDecimal("180.00"), abertura));
        q102 = quartos.save(new Quarto(primeiro, "102", "Standard", 3, new BigDecimal("220.00"), abertura));
        q201 = quartos.save(new Quarto(segundo, "201", "Luxo", 2, new BigDecimal("450.00"), abertura));
    }

    private ReservaResponse reservar(String nome, Quarto quarto, LocalDate entrada, LocalDate saida) {
        return reservas.criar(new ReservaRequest(nome, quarto.getId(), entrada, saida, 2, null));
    }

    @Test
    void incluiLivresEReservadosDoAndarComTotalCoerente() {
        ReservaResponse ana = reservar("Ana Souza", q101, DIA_10, DIA_12);
        reservar("Bruno Lima", q201, DIA_10, DIA_12);

        MapaResponse resposta = mapa.mapa(primeiro.getId(), DIA_11);

        assertThat(resposta.andarNumero()).isEqualTo(1);
        assertThat(resposta.data()).isEqualTo(DIA_11);
        assertThat(resposta.quartos()).extracting(QuartoNoMapa::identificacao, QuartoNoMapa::situacao)
            .containsExactly(tuple("101", SituacaoNoMapa.RESERVADO), tuple("102", SituacaoNoMapa.LIVRE));
        assertThat(resposta.quartos().get(0).reserva().id()).isEqualTo(ana.id());
        assertThat(resposta.quartos().get(1).reserva()).isNull();
        assertThat(resposta.totalQuartos()).isEqualTo(2);
        assertThat(resposta.totalReservados()).isEqualTo(1);
    }

    @Test
    void reservasSucessivasTrocamNoDiaDaSaida() {
        ReservaResponse primeira = reservar("Ana Souza", q101, DIA_10, DIA_12);
        ReservaResponse segunda = reservar("Bruno Lima", q101, DIA_12, DIA_14);

        assertThat(mapa.mapa(primeiro.getId(), DIA_11).quartos().get(0).reserva().id()).isEqualTo(primeira.id());
        MapaResponse dia12 = mapa.mapa(primeiro.getId(), DIA_12);
        assertThat(dia12.quartos().get(0).reserva().id()).isEqualTo(segunda.id());
        assertThat(dia12.chegadas()).extracting(ReservaResponse::id).containsExactly(segunda.id());
        assertThat(dia12.saidas()).extracting(ReservaResponse::id).containsExactly(primeira.id());
    }

    @Test
    void mesmoCriterioDePernoiteParaQualquerData() {
        reservar("Ana Souza", q101, DIA_10, DIA_12);

        assertThat(mapa.mapa(primeiro.getId(), DIA_10.minusDays(1)).totalReservados()).isZero();
        assertThat(mapa.mapa(primeiro.getId(), DIA_10).totalReservados()).isEqualTo(1);
        assertThat(mapa.mapa(primeiro.getId(), DIA_12).totalReservados()).as("a noite da saída fica livre").isZero();
    }

    @Test
    void refleteEdicoesECancelamentosNasConsultasSeguintes() {
        ReservaResponse ana = reservar("Ana Souza", q101, DIA_10, DIA_12);
        ReservaResponse bruno = reservar("Bruno Lima", q102, DIA_10, DIA_12);

        reservas.cancelar(ana.id(), "Hóspede desistiu");
        reservas.editar(bruno.id(), new ReservaRequest("Bruno Lima", q102.getId(), DIA_12, DIA_14, 2, null));

        assertThat(mapa.mapa(primeiro.getId(), DIA_11).totalReservados()).isZero();
        assertThat(mapa.mapa(primeiro.getId(), DIA_13).quartos())
            .extracting(QuartoNoMapa::identificacao, QuartoNoMapa::situacao)
            .containsExactly(tuple("101", SituacaoNoMapa.LIVRE), tuple("102", SituacaoNoMapa.RESERVADO));
    }

    @Test
    void recusaAndarInexistenteEDataAusente() {
        assertThatThrownBy(() -> mapa.mapa(999L, DIA_10)).isInstanceOf(RecursoNaoEncontradoException.class)
            .hasMessage("Andar 999 não encontrado");
        assertThatThrownBy(() -> mapa.mapa(primeiro.getId(), null)).isInstanceOf(RegraNegocioException.class)
            .hasMessage("Informe a data da noite consultada");
        assertThatThrownBy(() -> mapa.mapa(null, DIA_10)).isInstanceOf(RegraNegocioException.class)
            .hasMessage("Informe o andar");
    }

    @Test
    void reservasDoPeriodoTrazemAsQueOcupamAlgumaNoiteSemAsCanceladas() {
        ReservaResponse antes = reservar("Ana Souza", q101, DIA_10.minusDays(3), DIA_11);
        reservar("Bruno Lima", q102, DIA_10.minusDays(3), DIA_10);
        ReservaResponse cancelada = reservar("Carla Reis", q102, DIA_11, DIA_12);
        reservas.cancelar(cancelada.id(), "Desistiu");
        ReservaResponse segundoAndar = reservar("Davi Nunes", q201, DIA_12, DIA_14);
        reservar("Eva Prado", q101, DIA_14, DIA_14.plusDays(1));

        assertThat(mapa.reservasNoPeriodo(DIA_10, DIA_14, null)).extracting(ReservaResponse::id)
            .as("a que sai no dia 10 e a que entra no dia 14 não ocupam noites de [10, 14)")
            .containsExactly(antes.id(), segundoAndar.id());
        assertThat(mapa.reservasNoPeriodo(DIA_10, DIA_14, segundo.getId())).extracting(ReservaResponse::id)
            .containsExactly(segundoAndar.id());
    }

    @Test
    void periodoInvalidoOuLongoDemaisERecusado() {
        assertThatThrownBy(() -> mapa.reservasNoPeriodo(DIA_12, DIA_12, null)).isInstanceOf(RegraNegocioException.class)
            .hasMessage("O fim do período deve ser posterior ao início");
        assertThatThrownBy(() -> mapa.reservasNoPeriodo(DIA_10, DIA_10.plusDays(63), null))
            .isInstanceOf(RegraNegocioException.class).hasMessage("Consulte no máximo 62 noites por vez");
        assertThatThrownBy(() -> mapa.reservasNoPeriodo(null, DIA_12, null)).isInstanceOf(RegraNegocioException.class)
            .hasMessage("Informe o início e o fim do período");
        assertThatThrownBy(() -> mapa.reservasNoPeriodo(DIA_10, DIA_12, 999L))
            .isInstanceOf(RecursoNaoEncontradoException.class).hasMessage("Andar 999 não encontrado");
    }
}
