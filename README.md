# Pernoite — Sistema de Gestão de Hospedagens

O Pernoite é um projeto acadêmico para a recepção de pequenos hotéis e pousadas. A entrega prevista reúne cadastro de andares e quartos, consulta de disponibilidade, criação, edição e cancelamento de reservas e um mapa temporal. Ao escolher um andar e uma data, a recepção poderá ver quais quartos estão reservados naquela noite.

O monorepo reúne a API Spring Boot em `back/` e a aplicação React com Vite, Tailwind CSS e TanStack Query em `front/`. A aplicação abre no mapa temporal com o fluxo do dia (quem chega, quem pernoita e quem sai) e consome a API por HTTP com JSON. A barra superior leva às reservas, à nova reserva e aos cadastros. A API está documentada no Swagger, em `/swagger-ui.html`. As funcionalidades seguem a [divisão de atividades de backend e frontend](entrega/divisao-de-atividades.md) e o [escopo revisado](entrega/redefinicao-de-escopo.md). A conferência contra o enunciado da entrega final está em [requisitos da entrega final](entrega/requisitos-entrega-final.md).

Consulte o [guia de commits, PRs e testes](docs/contribuicao.md) antes de contribuir.

## Iniciar o projeto

A partir da raiz, use dois terminais. No primeiro, com JDK 21 e Maven:

```sh
cd back
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

No segundo, com Node 22.12+ e npm:

```sh
cd front
npm ci
npm run dev
```

Abra a URL impressa pelo Vite. O mapa exibe as reservas do seed de demonstração, lidas da API. Em **Cadastros**, a aplicação verifica a conexão ao abrir, e o botão **Verificar conexão** repete a chamada a `/api/health`. O proxy de desenvolvimento encaminha `/api` ao Spring em `http://127.0.0.1:8080`. Para outra porta, defina `BACKEND_URL` em `front/.env.local` e reinicie o Vite. Em hospedagem estática, configure o servidor para encaminhar `/api` ao backend.

## Fontes de dados do frontend

Por padrão, o frontend usa a API do Spring. Suba o backend, com ou sem o perfil `dev`: o seed recria um hotel fictício a cada start (veja abaixo). Para trabalhar sem backend, crie `front/.env.local` com `VITE_FONTE=mock`. A barra superior mostra **Dados de demonstração** nesse modo.

As consultas usam TanStack Query, e o [provider](front/src/contexts/HotelContexts.jsx) recebe os repositórios montados em [repositorios.js](front/src/data/repositorios.js):

| Repositório | API | Observação |
|---|---|---|
| `estrutura.listar()` | `GET /api/quartos` | Os andares são derivados dos quartos até existir `GET /api/andares` (issue #1). Andar sem quarto não aparece. |
| `quartos` | `GET/POST /api/quartos`, `PUT/DELETE /api/quartos/{id}`, `GET /api/quartos/disponiveis` | CRUD na tela **Cadastros**. `ignorarReserva` desconsidera a reserva em edição. |
| `reservas.criar` / `editar` | `POST /api/reservas`, `PUT /api/reservas/{id}` | |
| `reservas.buscarPorNome` / `detalhar` / `cancelar` | `GET /api/reservas?nome=`, `GET /api/reservas/{id}`, `POST /api/reservas/{id}/cancelamento` | A busca usa o início do nome. |
| `reservas.listarPeriodo` | `GET /api/mapa/reservas?inicio=&fim=&andarId=` | Reservas confirmadas ou em andamento que ocupam alguma noite de `[inicio, fim)`. Alimenta a grade e o fluxo do dia. |

O backend também expõe `GET /api/mapa?andarId=&data=` (issue #5): os quartos do andar na noite consultada, com situação, reserva vigente, total de reservados, chegadas e saídas.

## Documentação da API (Swagger)

Com o backend rodando, abra `http://localhost:8080/swagger-ui.html`. A página lista os endpoints por recurso (Quartos, Reservas, Mapa temporal e Saúde), com verbos, parâmetros, modelos de dados e respostas de erro, e permite testá-los pelo botão **Try it out**. O contrato OpenAPI em JSON fica em `http://localhost:8080/v3/api-docs`. As duas rotas não exigem login.

O CRUD completo exigido na entrega é o de quartos: `POST /api/quartos`, `GET /api/quartos`, `GET /api/quartos/{id}`, `PUT /api/quartos/{id}` e `DELETE /api/quartos/{id}`. Um quarto com reservas, mesmo canceladas, não pode ser excluído, porque as reservas continuam consultáveis.

As páginas são escolhidas pelo hash da URL (`#mapa?noite=…&andar=…&reserva=…`, `#reservas?nome=Ana`, `#nova?reserva=7`, `#cadastros`), definido em [navegacao.js](front/src/navegacao.js).

Dentro de `front/`, execute `npm test` para rodar os testes unitários e `npm run build` para gerar a versão de produção em `dist/`. Os comandos Maven abaixo devem ser executados em `back/`.

## Estado atual

A camada de persistência da Etapa 1 está implementada: entidades JPA com relacionamentos, repositórios `JpaRepository` e testes de integração no H2. O diagrama de classes UML e o dicionário de dados estão no [documento técnico](docs/documentacao-tecnica.md#3-arquitetura-e-modelagem-de-dados). A API já atende quartos, disponibilidade, reservas e mapa temporal; o cadastro de andares está em andamento nas issues #1 e #6. O [modelo UML revisado](docs/uml/README.md) descreve o domínio da entrega atual.

## Identificação da equipe

A equipe é composta por cinco integrantes:

| Nome completo | Papel |
|---|---|
| Matheus Forte de Melo | Líder |
| Geison Carlos Melo | Integrante |
| Luan Elizeu Santos | Integrante |
| Jeferson Machado | Integrante |
| Matheus Kuchenbecker | Integrante |

## Tecnologias e pré-requisitos

- JDK 21 recomendado, conforme a versão Java definida no [pom.xml do backend](back/pom.xml).
- Spring Boot 4.1.2, Maven, Spring Web MVC, Spring Data JPA, Validation e Spring Security.
- H2 em memória, com perfil Spring `dev`.
- Eclipse com integração Maven (m2e) ou IntelliJ IDEA, da JetBrains.
- Internet na primeira importação para baixar as dependências.

Não é necessário instalar H2 ou Tomcat separadamente. Configure o JDK tanto na IDE quanto no executor Maven.

## Executar no Eclipse

1. Em **Window > Preferences > Java > Installed JREs**, adicione e selecione o JDK 21.
2. Selecione **File > Import > Maven > Existing Maven Projects**.
3. Em **Root Directory**, selecione a pasta `back/` e conclua a importação.
4. Aguarde as dependências. Se necessário, use **Maven > Update Project** e confira o JDK em **Properties > Java Build Path**.
5. Em **Run > Run Configurations > Java Application**, crie uma configuração para o projeto.
6. Selecione a classe principal `br.com.hotelaria.hotelaria.HotelariaApplication`.
7. Em **Arguments > Program arguments**, informe `--spring.profiles.active=dev`.
8. Na aba **JRE**, selecione o JDK 21 e clique em **Run**.

Com Spring Tools instalado, também é possível executar como **Spring Boot App**, mantendo o perfil `dev`. A configuração Java Application não depende desse plugin. A integração Maven é fornecida pelo [Eclipse m2e](https://eclipse.dev/m2e/documentation/m2e-faq.html).

## Executar no IntelliJ IDEA (JetBrains)

1. Em **File > Open**, abra a pasta `back/` ou o arquivo `back/pom.xml` como projeto Maven.
2. Em **File > Project Structure > Project SDK**, selecione o JDK 21.
3. Aguarde a sincronização Maven. Confira também o JDK do importador e do runner em **Settings > Build, Execution, Deployment > Build Tools > Maven**.
4. Abra `HotelariaApplication.java` e execute o método `main` pelo ícone ao lado dele.
5. Em **Run > Edit Configurations**, edite a configuração criada e adicione `--spring.profiles.active=dev` em **Program arguments**; o campo pode estar em **Modify options**.
6. Se usar uma configuração Spring Boot com o campo **Active profiles**, você pode preencher `dev` nesse campo em vez do argumento.
7. Execute novamente a configuração.

O perfil `dev` é do Spring, não do Maven. A configuração Java **Application** pode ser utilizada mesmo sem os recursos específicos de Spring da IDE. Consulte a [documentação da JetBrains](https://www.jetbrains.com/help/idea/run-debug-configuration-spring-boot.html) e os [perfis Spring](https://docs.spring.io/spring-boot/reference/features/profiles.html).

## Validar a execução

Confirme no console o perfil `dev` e a inicialização na porta 8080. Abra `http://localhost:8080/api/health` no navegador ou execute:

```bash
curl -i http://localhost:8080/api/health
```

Resposta esperada: HTTP `200`, com os campos abaixo, cuja ordem pode variar:

```json
{
  "status": "UP",
  "message": "API Funcional! :3"
}
```

O healthcheck confirma que a API responde; não verifica consultas ao banco. A raiz `/` não contém frontend. A segurança libera toda a API (`/api/**`), o Swagger e, no perfil `dev`, o `/h2-console`; as demais rotas exigem autenticação. Login por e-mail e perfis de usuário ainda não estão implementados.

## Banco, terminal e testes

`application-dev.properties` configura `jdbc:h2:mem:hotelaria` e `ddl-auto=create-drop`. O Hibernate gera as tabelas a partir das entidades ao iniciar, e a classe `DadosIniciaisDev` recria os dados fictícios de demonstração. Para consultar as tabelas, abra `http://localhost:8080/h2-console` com JDBC URL `jdbc:h2:mem:hotelaria`, usuário `sa` e senha vazia. O console só fica disponível no perfil `dev`. Os dados desaparecem ao encerrar a aplicação; essa configuração não atende à preservação de histórico da versão final.

Com JDK 21 e Maven instalado:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Para executar os testes existentes:

```bash
mvn test
```

Sem Maven instalado, use o Maven Wrapper: `./mvnw` no Git Bash, Linux e macOS, ou `mvnw.cmd` no Windows.

## Dados da Etapa 1 no H2 e conexão pelo DBeaver

Inicie a aplicação; o perfil `dev` (`--spring.profiles.active=dev` na IDE) acrescenta o console e a porta TCP do H2. A cada start, em qualquer perfil, a classe `DadosIniciaisDev` apaga os dados e recria um hotel fictício com 1 bloco, 3 andares, 10 quartos e 14 reservas, com datas relativas ao dia atual. Há hóspedes chegando, pernoitando e saindo hoje, uma troca de hóspede no dia da saída, duas reservas de "Marina Costa" e uma reserva cancelada. Todas as demais são confirmadas e podem ser editadas, porque check-in e check-out ficam fora do escopo. Para iniciar com o banco vazio, use `app.seed.enabled=false`. Os testes já desligam o seed em `back/src/test/resources/application.properties`.

Por ser um projeto acadêmico sem tela de login, a API (`/api/**`) fica liberada sem autenticação e sem token CSRF em qualquer perfil. Antes de expor o sistema fora da sala de aula, é preciso trocar isso por autenticação de verdade.

No DBeaver, crie uma conexão **H2**, selecione a configuração por URL e informe:

| Campo | Valor |
|---|---|
| URL JDBC | `jdbc:h2:tcp://localhost:9092/mem:hotelaria` |
| Usuário | `sa` |
| Senha | Vazia |
| Schema | `PUBLIC` |

Use o driver H2 compatível com a versão resolvida pelo Maven. Mantenha a aplicação rodando enquanto usa o DBeaver. O servidor TCP só inicia no perfil `dev` e aceita clientes locais, sem `-tcpAllowOthers`. A porta pode ser alterada em `app.h2.tcp-port` no arquivo `application-dev.properties`; ajuste a URL do DBeaver se mudar essa porta.

Não use `jdbc:h2:mem:hotelaria` no DBeaver: isso criaria outro banco na JVM do cliente. O acesso ao banco em memória da aplicação precisa ser via TCP, conforme a [documentação do H2](https://h2database.com/html/features.html#in_memory_databases).

Para conferir os dados:

```sql
SELECT * FROM PUBLIC.QUARTO;
SELECT * FROM PUBLIC.HOSPEDE;
SELECT * FROM PUBLIC.RESERVA;
```

O banco é temporário: os dados são recriados a cada reinicialização. Os funcionários fictícios `admin@hotel.local` / `admin123` e `recepcao@hotel.local` / `recepcao123` são registros de demonstração, não credenciais de conexão ao banco; o login da aplicação ainda precisa ser implementado.

## Documentação de desenvolvimento

| Documento | Conteúdo |
|---|---|
| [Documentação técnica](docs/documentacao-tecnica.md) | Sumário da Etapa 1 e pendências de modelagem |
| [Requisitos da entrega final](entrega/requisitos-entrega-final.md) | Conferência do projeto contra o enunciado: Swagger, telas, CRUD e formato de submissão |
| [Escopo revisado](entrega/redefinicao-de-escopo.md) | Funcionalidades, limites e critérios de aceite da entrega atual |
| [Requisitos revisados](docs/requisitos.md) | Regras e critérios de aceite da entrega atual, com referências às issues |
| [UML revisado](docs/uml/README.md) | Modelo de classes, casos de uso e sequência da consulta temporal |
| [Legado](docs/legado/README.md) | Requisitos e diagramas da proposta anterior |
| [Termo de abertura](docs/termo-de-abertura.md) | Justificativa, entregáveis e riscos |
| [TODO](docs/todo.md) | Checklist da Etapa 1 |
| [Contexto](docs/context.md) | Decisões e estado do código registrados na Etapa 1 |

Antes de implementar, consulte as regras temporais e de concorrência. Consulte os critérios de aceite da issue de backend ou frontend correspondente.
