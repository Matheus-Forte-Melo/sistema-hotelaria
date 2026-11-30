package br.com.hotelaria.hotelaria.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import br.com.hotelaria.hotelaria.dto.AndarRequest;
import br.com.hotelaria.hotelaria.dto.AndarResponse;
import br.com.hotelaria.hotelaria.exception.RegraNegocioException;
import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Bloco;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;

@DataJpaTest
@Import(AndarService.class)
class AndarServiceTest {

    @Autowired
    private AndarService service;

    @Autowired
    private AndarRepository andarRepository;

    @Autowired
    private BlocoRepository blocoRepository;

    @Test
    void deveCriarAndarAssociandoBlocoFixoEDevolverOrdenadosPorNumero() {
        Bloco bloco = blocoRepository.save(new Bloco(AndarService.NOME_BLOCO_FIXO));
        andarRepository.save(new Andar(bloco, 3));
        andarRepository.save(new Andar(bloco, 1));

        AndarResponse criado = service.cadastrar(new AndarRequest(2));
        List<AndarResponse> listagem = service.listarOrdenados();

        assertNotNull(criado.id());
        assertEquals(2, criado.numero());
        assertEquals(List.of(1, 2, 3), listagem.stream().map(AndarResponse::numero).toList());

        Andar persistido = andarRepository.findById(criado.id()).orElseThrow();
        assertEquals(AndarService.NOME_BLOCO_FIXO, persistido.getBloco().getNome());
    }

    @Test
    void deveRejeitarNumeroDeAndarDuplicadoEManterQuantidadeDeRegistros() {
        service.cadastrar(new AndarRequest(2));

        assertThrows(RegraNegocioException.class, () -> service.cadastrar(new AndarRequest(2)));
        assertEquals(1, service.listarOrdenados().size());
    }
}