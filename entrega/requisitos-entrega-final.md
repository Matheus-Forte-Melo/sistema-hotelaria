# Pernoite — Requisitos da entrega final

Este documento confere o projeto contra o enunciado da entrega final e registra o que foi feito para atender cada item. O Pernoite segue a **Opção A: API RESTful e front-end separado**. A API Spring Boot está em `back/` e a aplicação React em `front/`.

## Formato de submissão

O enunciado aceita o link do repositório Git ou um arquivo `.zip` com o código e a documentação. A equipe envia o link do repositório: <https://github.com/Matheus-Forte-Melo/sistema-hotelaria>. A hospedagem da aplicação na internet não é exigida.

## Conferência dos requisitos

| Requisito do enunciado | Situação | Onde está |
|---|---|---|
| Back-end isolado em Spring Boot | Atendido | `back/`, API REST em `/api/**` |
| Swagger (OpenAPI) com `/swagger-ui.html` ativa, mapeando endpoints, verbos e modelos de dados | Atendido nesta entrega | springdoc-openapi; contrato em `/v3/api-docs` |
| Verbos GET, POST, PUT e DELETE | Atendido nesta entrega | O DELETE entrou com a exclusão de quartos |
| Mínimo de duas telas web consumindo a API por HTTP (JSON) | Atendido | Mapa, Reservas, Nova reserva e Cadastros; a fonte padrão é a API |
| CRUD completo e funcional | Atendido nesta entrega | Quartos: cadastrar, listar, consultar, editar e excluir, na API e na tela Cadastros |

As reservas também têm criação, consulta, edição e cancelamento. O cancelamento preserva a reserva com a situação Cancelada (regra 4 do [escopo revisado](redefinicao-de-escopo.md)), por isso as reservas não têm exclusão física.

## Lacunas encontradas e decisões

### 1. Documentação da API com Swagger

Nenhuma branch tinha o Swagger. A entrega acrescenta o `springdoc-openapi-starter-webmvc-ui` 3.2.0, gerado para o Spring Boot 4.1.2 usado pelo projeto.

- `/swagger-ui.html` abre a interface do Swagger, e `/v3/api-docs` devolve o contrato OpenAPI em JSON.
- O `SecurityConfig` libera essas rotas sem login, como já acontece com `/api/**`.
- Os controllers ganham `@Tag` e `@Operation` com a descrição de cada endpoint e das respostas de erro (400, 404, 409 e 422).

### 2. CRUD completo de quartos

Antes, os quartos só podiam ser cadastrados e listados. Agora a API completa o CRUD:

| Operação | Endpoint | Regras |
|---|---|---|
| Cadastrar | `POST /api/quartos` | Sem mudança. |
| Listar | `GET /api/quartos?andarId=` | Sem mudança. |
| Consultar | `GET /api/quartos/{id}` | 404 se o quarto não existir. |
| Editar | `PUT /api/quartos/{id}` | Mesmos campos e validações do cadastro. A identificação continua única no hotel, sem contar o próprio quarto. A capacidade não pode ficar abaixo do grupo de uma reserva confirmada ou em andamento que ainda não terminou. A nova diária padrão vale só para reservas novas: as existentes mantêm a diária acordada (RF12). |
| Excluir | `DELETE /api/quartos/{id}` | 204 sem corpo. Um quarto com reservas, inclusive canceladas, não pode ser excluído, porque as reservas continuam consultáveis (regra 4). |

As recusas seguem o padrão da API: `{"mensagem": ...}` com 404 para quarto ou andar inexistente e 422 para as regras de negócio.

Na tela **Cadastros**, cada quarto da lista do andar ganha os botões **Editar** e **Excluir**. A edição reaproveita o formulário de cadastro. A exclusão pede confirmação e mostra o motivo quando a API recusa.

### 3. Telas consumindo a API

Desde a integração de 29/11, o front usa a API do Spring por padrão. Os dados de demonstração só aparecem com `VITE_FONTE=mock`. As telas e os endpoints que elas consomem estão no [README](../README.md#fontes-de-dados-do-frontend).

## Fora desta entrega

- O cadastro de andares está nos PRs #16 e #17, do Jeferson (issues #1 e #6). Este trabalho não altera os arquivos desses PRs.
- A autenticação continua fora do escopo: a API fica liberada sem login, como registrado no `SecurityConfig`.

## Como conferir

1. Inicie o backend e abra <http://localhost:8080/swagger-ui.html>. Todos os endpoints aparecem agrupados por recurso, com verbos, parâmetros e modelos.
2. Inicie o front e abra **Cadastros**. Cadastre, edite e exclua um quarto sem reservas. Tente excluir um quarto do seed com reservas e confira a recusa.
3. Rode `./mvnw test` em `back/` e `npm test` em `front/`.
