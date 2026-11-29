package br.com.hotelaria.hotelaria.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hotelaria.hotelaria.dto.QuartoRequest;
import br.com.hotelaria.hotelaria.dto.QuartoResponse;
import br.com.hotelaria.hotelaria.exception.RecursoNaoEncontradoException;
import br.com.hotelaria.hotelaria.exception.RegraNegocioException;
import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Quarto;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;

/**
 * CRUD de quartos (issue #2, RF03 e RF04, e entrega final). O quarto pertence a um andar e guarda
 * identificação, capacidade e diária padrão. Categoria e data de ativação existem no modelo, mas
 * ficaram fora do escopo revisado: recebem valores padrão.
 */
@Service
public class QuartoService {

    static final String CATEGORIA_PADRAO = "Padrão";
    private static final ZoneId ZONA_HOTEL = ZoneId.of("America/Sao_Paulo");

    private final QuartoRepository quartos;
    private final AndarRepository andares;

    public QuartoService(QuartoRepository quartos, AndarRepository andares) {
        this.quartos = quartos;
        this.andares = andares;
    }

    @Transactional
    public QuartoResponse cadastrar(QuartoRequest pedido) {
        Andar andar = buscarAndar(pedido.andarId());
        String identificacao = pedido.identificacao().trim();
        if (quartos.existsByAndarBlocoIdAndIdentificacaoIgnoreCase(andar.getBloco().getId(), identificacao)) {
            throw new RegraNegocioException("Já existe um quarto com a identificação " + identificacao);
        }
        Quarto quarto = new Quarto(andar, identificacao, CATEGORIA_PADRAO, pedido.capacidade(),
            pedido.valorDiariaPadrao(), LocalDate.now(ZONA_HOTEL));
        return QuartoResponse.de(quartos.saveAndFlush(quarto));
    }

    /** Quartos do andar informado ou, sem andar, de todo o hotel ordenados por andar. */
    @Transactional(readOnly = true)
    public List<QuartoResponse> listar(Long andarId) {
        List<Quarto> encontrados = andarId == null ? quartos.listarTodos() : quartos.listarDoAndar(andarId);
        return encontrados.stream().map(QuartoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public QuartoResponse consultar(Long id) {
        return QuartoResponse.de(quartos.buscarComAndar(id).orElseThrow(() -> naoEncontrado(id)));
    }

    /**
     * Edita andar, identificação, capacidade e diária padrão. Bloqueia o quarto como a criação de reservas,
     * para que uma reserva nova não escape da verificação de capacidade. A diária nova vale só para reservas
     * novas: as existentes guardam a diária acordada (RF12).
     */
    @Transactional
    public QuartoResponse editar(Long id, QuartoRequest pedido) {
        Quarto quarto = quartos.findByIdParaAtualizacao(id).orElseThrow(() -> naoEncontrado(id));
        Andar andar = buscarAndar(pedido.andarId());
        String identificacao = pedido.identificacao().trim();
        if (quartos.existsByAndarBlocoIdAndIdentificacaoIgnoreCaseAndIdNot(andar.getBloco().getId(), identificacao, id)) {
            throw new RegraNegocioException("Já existe um quarto com a identificação " + identificacao);
        }
        Integer maiorGrupo = quartos.maiorGrupoAtivo(id, LocalDate.now(ZONA_HOTEL));
        if (maiorGrupo != null && pedido.capacidade() < maiorGrupo) {
            throw new RegraNegocioException("O quarto tem reserva ativa para " + maiorGrupo
                + " pessoas. A capacidade deve ser pelo menos " + maiorGrupo);
        }
        quarto.alterarCadastro(andar, identificacao, pedido.capacidade(), pedido.valorDiariaPadrao());
        return QuartoResponse.de(quartos.saveAndFlush(quarto));
    }

    /** Exclui um quarto sem histórico. Reservas, mesmo canceladas, continuam consultáveis (regra 4) e impedem a exclusão. */
    @Transactional
    public void excluir(Long id) {
        Quarto quarto = quartos.findByIdParaAtualizacao(id).orElseThrow(() -> naoEncontrado(id));
        if (quartos.possuiReservas(id)) {
            throw new RegraNegocioException("O quarto " + quarto.getIdentificacao()
                + " tem reservas registradas e não pode ser excluído");
        }
        if (quartos.possuiIndisponibilidades(id)) {
            throw new RegraNegocioException("O quarto " + quarto.getIdentificacao()
                + " tem bloqueios registrados e não pode ser excluído");
        }
        quartos.delete(quarto);
        quartos.flush();
    }

    private Andar buscarAndar(Long andarId) {
        return andares.findById(andarId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Andar " + andarId + " não encontrado"));
    }

    private static RecursoNaoEncontradoException naoEncontrado(Long id) {
        return new RecursoNaoEncontradoException("Quarto " + id + " não encontrado");
    }
}
