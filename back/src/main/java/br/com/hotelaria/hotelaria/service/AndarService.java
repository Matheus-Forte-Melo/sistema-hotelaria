package br.com.hotelaria.hotelaria.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hotelaria.hotelaria.dto.AndarRequest;
import br.com.hotelaria.hotelaria.dto.AndarResponse;
import br.com.hotelaria.hotelaria.exception.RegraNegocioException;
import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Bloco;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;

/** Cadastro e listagem de andares vinculados ao bloco fixo do hotel (RF03 / issue #1). */
@Service
public class AndarService {

    public static final String NOME_BLOCO_FIXO = "Principal";

    private final AndarRepository andares;
    private final BlocoRepository blocos;

    public AndarService(AndarRepository andares, BlocoRepository blocos) {
        this.andares = andares;
        this.blocos = blocos;
    }

    @Transactional
    public AndarResponse cadastrar(AndarRequest pedido) {
        if (pedido == null || pedido.numero() == null) {
            throw new RegraNegocioException("Informe o número do andar");
        }
        Bloco blocoFixo = obterOuCriarBlocoFixo();
        if (blocoFixo.getId() != null && andares.existsByBlocoIdAndNumero(blocoFixo.getId(), pedido.numero())) {
            throw new RegraNegocioException("Já existe um andar com o número " + pedido.numero());
        }
        Andar salvo = andares.save(new Andar(blocoFixo, pedido.numero()));
        return AndarResponse.de(salvo);
    }

    @Transactional(readOnly = true)
    public List<AndarResponse> listarOrdenados() {
        return blocos.findByNomeIgnoreCase(NOME_BLOCO_FIXO)
            .map(bloco -> andares.findByBlocoIdOrderByNumero(bloco.getId()).stream()
                .map(AndarResponse::de)
                .toList())
            .orElseGet(List::of);
    }

    @Transactional
    public Bloco obterOuCriarBlocoFixo() {
        return blocos.findByNomeIgnoreCase(NOME_BLOCO_FIXO)
            .orElseGet(() -> blocos.save(new Bloco(NOME_BLOCO_FIXO)));
    }
}