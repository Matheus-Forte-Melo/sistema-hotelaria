package br.com.hotelaria.hotelaria.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;

/** Cabeçalho e grupos do contrato OpenAPI. A interface fica em /swagger-ui.html e o JSON em /v3/api-docs. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pernoiteOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Pernoite API")
                .version("1.0")
                .description("""
                    API da recepção do Pernoite: quartos, disponibilidade, reservas e mapa temporal.

                    Datas usam o formato AAAA-MM-DD, e a saída é exclusiva: uma reserva de 10 a 12 ocupa \
                    as noites de 10 e 11. As recusas devolvem `{"mensagem": ...}`. Erros de validação também \
                    trazem `campos`, com o motivo de cada campo. A API não exige login.
                    """))
            .addTagsItem(new Tag().name("Quartos").description("CRUD de quartos e busca de disponibilidade"))
            .addTagsItem(new Tag().name("Reservas").description("Criação, edição, busca, consulta e cancelamento de reservas"))
            .addTagsItem(new Tag().name("Mapa temporal").description("Ocupação dos quartos por noite"))
            .addTagsItem(new Tag().name("Saúde").description("Verificação de que a API está no ar"));
    }
}
