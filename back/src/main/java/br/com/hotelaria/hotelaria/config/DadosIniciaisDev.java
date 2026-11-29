package br.com.hotelaria.hotelaria.config;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.hotelaria.hotelaria.model.Andar;
import br.com.hotelaria.hotelaria.model.Bloco;
import br.com.hotelaria.hotelaria.model.Funcionario;
import br.com.hotelaria.hotelaria.model.Hospede;
import br.com.hotelaria.hotelaria.model.Indisponibilidade;
import br.com.hotelaria.hotelaria.model.Perfil;
import br.com.hotelaria.hotelaria.model.Quarto;
import br.com.hotelaria.hotelaria.model.Reserva;
import br.com.hotelaria.hotelaria.repository.AndarRepository;
import br.com.hotelaria.hotelaria.repository.BlocoRepository;
import br.com.hotelaria.hotelaria.repository.CorrecaoHistoricoRepository;
import br.com.hotelaria.hotelaria.repository.CorrecaoIndisponibilidadeRepository;
import br.com.hotelaria.hotelaria.repository.FuncionarioRepository;
import br.com.hotelaria.hotelaria.repository.HospedeRepository;
import br.com.hotelaria.hotelaria.repository.IndisponibilidadeRepository;
import br.com.hotelaria.hotelaria.repository.QuartoRepository;
import br.com.hotelaria.hotelaria.repository.ReservaRepository;

/**
 * Seed de desenvolvimento: a cada inicialização apaga os dados e recria um hotel fictício com datas relativas
 * a hoje, para o mapa sempre ter quem chega, quem pernoita e quem sai.
 * Roda só no perfil {@code dev}; {@code app.seed.enabled=false} desliga mesmo em dev. Nunca roda em produção.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DadosIniciaisDev implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosIniciaisDev.class);
    private static final ZoneId ZONA_HOTEL = ZoneId.of("America/Sao_Paulo");

    private final FuncionarioRepository funcionarios;
    private final BlocoRepository blocos;
    private final AndarRepository andares;
    private final QuartoRepository quartos;
    private final HospedeRepository hospedes;
    private final ReservaRepository reservas;
    private final IndisponibilidadeRepository indisponibilidades;
    private final CorrecaoHistoricoRepository correcoes;
    private final CorrecaoIndisponibilidadeRepository correcoesIndisponibilidade;

    public DadosIniciaisDev(FuncionarioRepository funcionarios, BlocoRepository blocos, AndarRepository andares,
            QuartoRepository quartos, HospedeRepository hospedes, ReservaRepository reservas,
            IndisponibilidadeRepository indisponibilidades, CorrecaoHistoricoRepository correcoes,
            CorrecaoIndisponibilidadeRepository correcoesIndisponibilidade) {
        this.funcionarios = funcionarios;
        this.blocos = blocos;
        this.andares = andares;
        this.quartos = quartos;
        this.hospedes = hospedes;
        this.reservas = reservas;
        this.indisponibilidades = indisponibilidades;
        this.correcoes = correcoes;
        this.correcoesIndisponibilidade = correcoesIndisponibilidade;
    }

    @Override
    @Transactional
    public void run(String... args) {
        popular(LocalDate.now(ZONA_HOTEL));
    }

    /** Apaga tudo e recria os dados de demonstração em torno de {@code hoje}. */
    @Transactional
    public void popular(LocalDate hoje) {
        apagarTudo();
        LocalDate abertura = hoje.minusYears(1);
        PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

        Funcionario admin = funcionarios.save(new Funcionario("Administrador", "admin@hotel.local",
            encoder.encode("admin123"), Perfil.ADMINISTRADOR));
        Funcionario recepcao = funcionarios.save(new Funcionario("Recepção", "recepcao@hotel.local",
            encoder.encode("recepcao123"), Perfil.RECEPCIONISTA));

        // O escopo revisado usa um bloco fixo; os andares se distinguem pelo número.
        Bloco bloco = blocos.save(new Bloco("Principal"));
        Andar primeiro = andares.save(new Andar(bloco, 1));
        Andar segundo = andares.save(new Andar(bloco, 2));
        Andar terceiro = andares.save(new Andar(bloco, 3));

        Quarto q101 = quarto(primeiro, "101", "Standard", 2, "180.00", abertura);
        Quarto q102 = quarto(primeiro, "102", "Standard", 3, "220.00", abertura);
        Quarto q103 = quarto(primeiro, "103", "Família", 4, "320.00", abertura);
        Quarto q104 = quarto(primeiro, "104", "Standard", 2, "180.00", abertura);
        Quarto q201 = quarto(segundo, "201", "Standard", 2, "190.00", abertura);
        Quarto q202 = quarto(segundo, "202", "Família", 4, "260.00", abertura);
        Quarto q203 = quarto(segundo, "203", "Standard", 3, "230.00", abertura);
        Quarto q204 = quarto(segundo, "204", "Standard", 2, "190.00", abertura);
        Quarto q301 = quarto(terceiro, "301", "Luxo", 2, "450.00", abertura);
        Quarto q302 = quarto(terceiro, "302", "Luxo", 3, "480.00", abertura);

        // Nomes fictícios; só o necessário para o check-in (nome e nascimento), sem documentos.
        LocalDate adulto = hoje.minusYears(35);

        // Estadia finalizada no passado
        hospedado(reserva(q101, "John Smith", hoje.minusDays(10), hoje.minusDays(7), 1, "170.00", recepcao),
            hospede("John Smith", adulto)).fazerCheckOut(momento(hoje.minusDays(7), 11));

        // Hospedados agora (em andamento); Paula e Lucas saem hoje
        hospedado(reserva(q101, "Marina Costa", hoje.minusDays(2), hoje.plusDays(1), 2, "180.00", recepcao),
            hospede("Marina Costa", adulto), hospede("Pedro Costa", adulto));
        hospedado(reserva(q103, "Ana Souza", hoje.minusDays(1), hoje.plusDays(3), 3, "320.00", recepcao),
            hospede("Ana Souza", adulto), hospede("Bruno Souza", adulto), hospede("Lia Souza", hoje.minusYears(8)));
        hospedado(reserva(q104, "Paula Reis", hoje.minusDays(2), hoje, 1, "180.00", recepcao),
            hospede("Paula Reis", adulto));
        hospedado(reserva(q202, "Lucas Prado", hoje.minusDays(3), hoje, 2, "250.00", recepcao),
            hospede("Lucas Prado", adulto), hospede("Júlia Prado", adulto));
        hospedado(reserva(q204, "Tiago Nunes", hoje.minusDays(1), hoje.plusDays(2), 1, "190.00", recepcao),
            hospede("Tiago Nunes", adulto));

        // Chegam hoje; Sofia entra no 104 no dia em que Paula sai
        reserva(q102, "Rafael Lima", hoje, hoje.plusDays(3), 3, "220.00", recepcao);
        reserva(q104, "Sofia Ramos", hoje, hoje.plusDays(2), 2, "175.00", recepcao);
        reserva(q201, "Bruno Alves", hoje, hoje.plusDays(2), 2, "190.00", recepcao);

        // Próximos dias, incluindo um segundo "Marina Costa" para a busca distinguir por quarto e período
        reserva(q302, "Helena Duarte", hoje.plusDays(1), hoje.plusDays(4), 3, "480.00", recepcao);
        reserva(q301, "Família Oliveira", hoje.plusDays(2), hoje.plusDays(5), 2, "450.00", recepcao);
        reserva(q203, "Marina Costa", hoje.plusDays(4), hoje.plusDays(6), 3, "230.00", recepcao);
        Reserva carla = reserva(q201, "Carla Lima", hoje.plusDays(5), hoje.plusDays(8), 2, "190.00", recepcao);
        carla.adicionarHospede(hospede("Carla Lima", adulto));

        // Cancelada: continua consultável, mas não ocupa o quarto
        Reserva cancelada = reserva(q102, "John Smith", hoje.plusDays(4), hoje.plusDays(6), 1, "180.00", recepcao);
        cancelada.cancelar(Instant.now(), "Hóspede desistiu da viagem");

        indisponibilidades.save(new Indisponibilidade(q103, hoje.plusDays(10), hoje.plusDays(15),
            "Manutenção do ar-condicionado", admin));

        reservas.flush();
        log.info("Seed de desenvolvimento: {} andares, {} quartos, {} reservas em torno de {}",
            andares.count(), quartos.count(), reservas.count(), hoje);
    }

    /** Ordem inversa das chaves estrangeiras. Reservas saem pela entidade, para limpar a tabela de hóspedes. */
    private void apagarTudo() {
        correcoesIndisponibilidade.deleteAllInBatch();
        correcoes.deleteAllInBatch();
        indisponibilidades.deleteAllInBatch();
        reservas.deleteAll();
        reservas.flush();
        hospedes.deleteAllInBatch();
        quartos.deleteAllInBatch();
        andares.deleteAllInBatch();
        blocos.deleteAllInBatch();
        funcionarios.deleteAllInBatch();
    }

    private Quarto quarto(Andar andar, String identificacao, String categoria, int capacidade, String diaria,
            LocalDate abertura) {
        return quartos.save(new Quarto(andar, identificacao, categoria, capacidade, new BigDecimal(diaria), abertura));
    }

    private Reserva reserva(Quarto quarto, String nome, LocalDate entrada, LocalDate saida, int pessoas, String diaria,
            Funcionario criadaPor) {
        return reservas.save(new Reserva(quarto, nome, entrada, saida, pessoas, new BigDecimal(diaria), criadaPor));
    }

    /** Identifica os ocupantes e faz o check-in no dia da entrada, deixando a reserva em andamento. */
    private Reserva hospedado(Reserva reserva, Hospede... ocupantes) {
        for (Hospede ocupante : ocupantes) {
            reserva.adicionarHospede(ocupante);
        }
        reserva.fazerCheckIn(momento(reserva.getDataEntradaPrevista(), 14), ZONA_HOTEL);
        return reserva;
    }

    private Hospede hospede(String nome, LocalDate nascimento) {
        return hospedes.save(new Hospede(nome, nascimento));
    }

    private static Instant momento(LocalDate data, int hora) {
        return data.atTime(hora, 0).atZone(ZONA_HOTEL).toInstant();
    }
}
