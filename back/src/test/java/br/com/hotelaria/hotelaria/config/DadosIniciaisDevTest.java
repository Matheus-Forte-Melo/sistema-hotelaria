package br.com.hotelaria.hotelaria.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Reserva;
import br.com.hotelaria.hotelaria.model.SituacaoReserva;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;
import br.com.hotelaria.hotelaria.repository.CorrecaoHistoricoRepository;
import br.com.hotelaria.hotelaria.repository.CorrecaoIndisponibilidadeRepository;
import br.com.hotelaria.hotelaria.repository.FuncionarioRepository;
import br.com.hotelaria.hotelaria.repository.HospedeRepository;
import br.com.hotelaria.hotelaria.repository.IndisponibilidadeRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;
import br.com.hotelaria.hotelaria.repository.ReservaRepository;

/** Seed de desenvolvimento: dados em torno de hoje, prontos para o mapa, e recriados do zero a cada execução. */
@DataJpaTest
class DadosIniciaisDevTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 29);

    @Autowired private FuncionarioRepository funcionarios;
    @Autowired private BlocoRepository blocos;
    @Autowired private AndarRepository andares;
    @Autowired private QuartoRepository quartos;
    @Autowired private HospedeRepository hospedes;
    @Autowired private ReservaRepository reservas;
    @Autowired private IndisponibilidadeRepository indisponibilidades;
    @Autowired private CorrecaoHistoricoRepository correcoes;
    @Autowired private CorrecaoIndisponibilidadeRepository correcoesIndisponibilidade;
    @Autowired private TestEntityManager em;

    private DadosIniciaisDev seed;

    @BeforeEach
    void setUp() {
        seed = new DadosIniciaisDev(funcionarios, blocos, andares, quartos, hospedes, reservas, indisponibilidades,
            correcoes, correcoesIndisponibilidade);
    }

    private List<Reserva> ativas() {
        return reservas.findAll().stream().filter(r -> r.getSituacao().isAtiva()).toList();
    }

    @Test
    void usaUmBlocoEAndaresDeNumerosDistintosComQuartos() {
        seed.popular(HOJE);

        assertThat(blocos.count()).isEqualTo(1);
        assertThat(andares.findAll()).extracting(Andar::getNumero).containsExactlyInAnyOrder(1, 2, 3);
        assertThat(quartos.count()).isGreaterThanOrEqualTo(10);
        andares.findAll().forEach(andar -> assertThat(quartos.findByAndarIdOrderByIdentificacao(andar.getId())).isNotEmpty());
    }

    @Test
    void temChegadasSaidasEHospedadosHoje() {
        seed.popular(HOJE);

        assertThat(ativas()).filteredOn(r -> r.getDataEntradaPrevista().equals(HOJE)).hasSizeGreaterThanOrEqualTo(2);
        assertThat(ativas()).filteredOn(r -> r.getDataSaidaPrevista().equals(HOJE)).hasSizeGreaterThanOrEqualTo(2);
        assertThat(reservas.findAll()).extracting(Reserva::getSituacao)
            .as("check-in e check-out ficam fora do escopo: só confirmadas e uma cancelada")
            .containsOnly(SituacaoReserva.CONFIRMADA, SituacaoReserva.CANCELADA)
            .filteredOn(situacao -> situacao == SituacaoReserva.CANCELADA).hasSize(1);
    }

    @Test
    void todaReservaNaoCanceladaPodeSerEditada() {
        seed.popular(HOJE);

        for (Reserva reserva : ativas()) {
            reserva.alterar(reserva.getQuarto(), reserva.getNomeHospede(), reserva.getDataEntradaPrevista(),
                reserva.getDataSaidaPrevista(), reserva.getQuantidadePessoas(), reserva.getValorDiaria());
        }
    }

    @Test
    void temReservasDeMesmoNomeEUmaTrocaDeHospedeNoDiaDaSaida() {
        seed.popular(HOJE);

        assertThat(reservas.findByNomeHospedeStartingWithIgnoreCaseOrderByDataEntradaPrevistaAscIdAsc("Marina Costa"))
            .hasSizeGreaterThanOrEqualTo(2);
        boolean troca = ativas().stream().anyMatch(sai -> ativas().stream().anyMatch(chega ->
            chega != sai && chega.getQuarto().equals(sai.getQuarto()) && chega.getDataEntradaPrevista().equals(sai.getDataSaidaPrevista())));
        assertThat(troca).isTrue();
    }

    @Test
    void naoCriaConflitosEntreReservasAtivas() {
        seed.popular(HOJE);

        for (Reserva reserva : ativas()) {
            assertThat(reservas.existeConflito(reserva.getQuarto().getId(), reserva.getDataEntradaPrevista(),
                reserva.getDataSaidaPrevista(), reserva.getId())).as(reserva.getNomeHospede()).isFalse();
        }
    }

    @Test
    void rodarDeNovoRecriaOsDadosSemDuplicar() {
        seed.popular(HOJE);
        long totalReservas = reservas.count();
        long totalQuartos = quartos.count();
        em.flush();
        em.clear();

        seed.popular(HOJE.plusDays(1));

        assertThat(reservas.count()).isEqualTo(totalReservas);
        assertThat(quartos.count()).isEqualTo(totalQuartos);
        assertThat(blocos.count()).isEqualTo(1);
        assertThat(ativas()).filteredOn(r -> r.getDataEntradaPrevista().equals(HOJE.plusDays(1)))
            .as("as datas acompanham o novo dia").isNotEmpty();
    }
}
