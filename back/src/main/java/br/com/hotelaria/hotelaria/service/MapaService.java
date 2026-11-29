package br.com.hotelaria.hotelaria.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hotelaria.hotelaria.dto.MapaResponse;
import br.com.hotelaria.hotelaria.dto.MapaResponse.QuartoNoMapa;
import br.com.hotelaria.hotelaria.dto.MapaResponse.SituacaoNoMapa;
import br.com.hotelaria.hotelaria.dto.ReservaResponse;
import br.com.hotelaria.hotelaria.exception.RecursoNaoEncontradoException;
import br.com.hotelaria.hotelaria.exception.RegraNegocioException;
import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Quarto;
import br.com.hotelaria.hotelaria.model.Reserva;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;
import br.com.hotelaria.hotelaria.repository.ReservaRepository;

/**
 * Mapa temporal de reservas (issue #5). Usa a convenção de pernoite da gravação e da disponibilidade:
 * uma reserva de 10 a 12 ocupa as noites de 10 e 11; a noite de 12 fica livre para outra entrada.
 * Só reservas ativas (confirmadas ou em andamento) ocupam o quarto.
 */
@Service
public class MapaService {

    /** Limite da consulta por período, para a grade não pedir meses de reservas de uma vez. */
    static final int MAXIMO_NOITES = 62;

    private final AndarRepository andares;
    private final QuartoRepository quartos;
    private final ReservaRepository reservas;

    public MapaService(AndarRepository andares, QuartoRepository quartos, ReservaRepository reservas) {
        this.andares = andares;
        this.quartos = quartos;
        this.reservas = reservas;
    }

    /** Todos os quartos do andar na noite {@code data}, com a reserva que ocupa cada um e o movimento do dia. */
    @Transactional(readOnly = true)
    public MapaResponse mapa(Long andarId, LocalDate data) {
        if (andarId == null) {
            throw new RegraNegocioException("Informe o andar");
        }
        if (data == null) {
            throw new RegraNegocioException("Informe a data da noite consultada");
        }
        Andar andar = buscarAndar(andarId);
        // Noites de data-1 e data: cobrem quem ocupa a noite, quem chega e quem sai na data.
        List<Reserva> doDia = reservas.listarAtivasNoPeriodo(data.minusDays(1), data.plusDays(1), andarId);
        Map<Long, Reserva> ocupando = doDia.stream()
            .filter(r -> ocupaNoite(r, data))
            .collect(Collectors.toMap(r -> r.getQuarto().getId(), Function.identity()));

        List<QuartoNoMapa> noMapa = quartos.listarDoAndar(andarId).stream()
            .map(quarto -> quartoNoMapa(quarto, ocupando.get(quarto.getId())))
            .toList();
        return new MapaResponse(
            data,
            andar.getId(),
            andar.getNumero(),
            noMapa.size(),
            (int) noMapa.stream().filter(q -> q.situacao() == SituacaoNoMapa.RESERVADO).count(),
            noMapa,
            doDia.stream().filter(r -> r.getDataEntradaPrevista().equals(data)).map(ReservaResponse::de).toList(),
            doDia.stream().filter(r -> r.getDataSaidaPrevista().equals(data)).map(ReservaResponse::de).toList());
    }

    /**
     * Reservas ativas que ocupam alguma noite de [inicio, fim), do andar ou de todos os andares.
     * Alimenta a grade de várias noites do frontend com uma consulta só.
     */
    @Transactional(readOnly = true)
    public List<ReservaResponse> reservasNoPeriodo(LocalDate inicio, LocalDate fim, Long andarId) {
        if (inicio == null || fim == null) {
            throw new RegraNegocioException("Informe o início e o fim do período");
        }
        if (!fim.isAfter(inicio)) {
            throw new RegraNegocioException("O fim do período deve ser posterior ao início");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) > MAXIMO_NOITES) {
            throw new RegraNegocioException("Consulte no máximo " + MAXIMO_NOITES + " noites por vez");
        }
        if (andarId != null) {
            buscarAndar(andarId);
        }
        return reservas.listarAtivasNoPeriodo(inicio, fim, andarId).stream().map(ReservaResponse::de).toList();
    }

    private Andar buscarAndar(Long andarId) {
        return andares.findById(andarId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Andar " + andarId + " não encontrado"));
    }

    private static boolean ocupaNoite(Reserva reserva, LocalDate noite) {
        return !reserva.getDataEntradaPrevista().isAfter(noite) && reserva.getDataSaidaPrevista().isAfter(noite);
    }

    private static QuartoNoMapa quartoNoMapa(Quarto quarto, Reserva reserva) {
        return new QuartoNoMapa(
            quarto.getId(),
            quarto.getIdentificacao(),
            quarto.getCapacidade(),
            quarto.getValorDiariaPadrao(),
            reserva == null ? SituacaoNoMapa.LIVRE : SituacaoNoMapa.RESERVADO,
            reserva == null ? null : ReservaResponse.de(reserva));
    }
}
