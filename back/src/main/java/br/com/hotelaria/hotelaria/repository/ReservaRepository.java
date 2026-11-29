package br.com.hotelaria.hotelaria.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.hotelaria.hotelaria.model.Reserva;
import br.com.hotelaria.hotelaria.model.SituacaoReserva;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    /**
     * Existe reserva ativa (confirmada ou em andamento) do quarto sobrepondo [inicio, fim)?
     * Reservas canceladas ou finalizadas não bloqueiam (RN09). {@code ignorarId} exclui a própria
     * reserva em alterações; use {@code null} na criação.
     */
    @Query("""
        select count(r) > 0 from Reserva r
        where r.quarto.id = :quartoId
          and r.situacao in (br.com.hotelaria.hotelaria.model.SituacaoReserva.CONFIRMADA,
                             br.com.hotelaria.hotelaria.model.SituacaoReserva.EM_ANDAMENTO)
          and r.dataEntradaPrevista < :fim
          and r.dataSaidaPrevista > :inicio
          and (:ignorarId is null or r.id <> :ignorarId)
        """)
    boolean existeConflito(@Param("quartoId") Long quartoId, @Param("inicio") LocalDate inicio,
        @Param("fim") LocalDate fim, @Param("ignorarId") Long ignorarId);

    /** Reservas do quarto que ocupam alguma noite de [inicio, fim), para mapa e detalhes. */
    @Query("""
        select r from Reserva r
        where r.quarto.id = :quartoId
          and r.dataEntradaPrevista < :fim
          and r.dataSaidaPrevista > :inicio
        order by r.dataEntradaPrevista
        """)
    List<Reserva> findByQuartoNoPeriodo(@Param("quartoId") Long quartoId, @Param("inicio") LocalDate inicio,
        @Param("fim") LocalDate fim);

    List<Reserva> findByQuartoIdAndSituacao(Long quartoId, SituacaoReserva situacao);

    /**
     * Busca da recepção pelo início do nome de referência ({@code LIKE 'termo%'}), sem diferenciar maiúsculas
     * (RF08, issue #4). O prefixo permite ao frontend filtrar localmente as buscas mais longas.
     * Inclui reservas canceladas, que continuam consultáveis (regra 4). Carrega quarto e andar para a resposta.
     */
    @EntityGraph(attributePaths = { "quarto", "quarto.andar" })
    List<Reserva> findByNomeHospedeStartingWithIgnoreCaseOrderByDataEntradaPrevistaAscIdAsc(String nome);

    /**
     * Reservas ativas (confirmadas ou em andamento) que ocupam alguma noite de [inicio, fim), do andar informado
     * ou de todos com {@code andarId} nulo. Mesmo critério de pernoite e de situação da disponibilidade (issue #5).
     */
    @EntityGraph(attributePaths = { "quarto", "quarto.andar" })
    @Query("""
        select r from Reserva r
        where r.situacao in (br.com.hotelaria.hotelaria.model.SituacaoReserva.CONFIRMADA,
                             br.com.hotelaria.hotelaria.model.SituacaoReserva.EM_ANDAMENTO)
          and r.dataEntradaPrevista < :fim
          and r.dataSaidaPrevista > :inicio
          and (:andarId is null or r.quarto.andar.id = :andarId)
        order by r.dataEntradaPrevista, r.id
        """)
    List<Reserva> listarAtivasNoPeriodo(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim,
        @Param("andarId") Long andarId);

    /** Histórico do hóspede (RF18). */
    List<Reserva> findByHospedesIdOrderByDataEntradaPrevistaDesc(Long hospedeId);
}
