# Sistema de Chamados — IFRN

API REST para abrir e acompanhar chamados de suporte do IFRN. Cada chamado é encaminhado ao setor responsável pela categoria; um técnico desse setor assume, conversa com o solicitante e registra a solução.

O acesso é autenticado por JWT, com três perfis: `ADMIN`, `SOLICITANTE` e `TECNICO`. Quem executa cada ação é sempre o usuário do token.

**Stack:** Java 21 · Spring Boot 4.1.2 (Web MVC, Data JPA, Security, Validation) · JWT (jjwt) · MapStruct · PostgreSQL 17 · Flyway · Lombok · JUnit 5 e Mockito · Docker Compose

## Sumário

1. [Como executar](#como-executar)
2. [Credenciais de teste](#credenciais-de-teste)
3. [Autenticação](#autenticação)
4. [Endpoints](#endpoints)
5. [Regras de negócio](#regras-de-negócio)
6. [Paginação, filtros e erros](#paginação-filtros-e-erros)
7. [Arquitetura](#arquitetura)
8. [Banco de dados](#banco-de-dados)
9. [Coleção de requisições](#coleção-de-requisições)
10. [Testes](#testes)

## Como executar

Pré-requisitos: Docker e Docker Compose. Não é preciso ter Java, Maven ou PostgreSQL instalados.

```bash
git clone https://github.com/Nathan1227n/ifrn-sistema-chamados-api.git
cd ifrn-sistema-chamados-api
docker compose up --build
```

O build compila a aplicação e roda os testes; se algum falhar, a imagem não é gerada. A API só inicia depois que o healthcheck confirma que o PostgreSQL está pronto, e o Flyway cria as tabelas e os dados iniciais. Ao aparecer `Started SistemaChamadosApplication`, a API está em **http://localhost:8080**.

| Comando | Efeito |
| --- | --- |
| `docker compose up -d --build` | Sobe em segundo plano (logs: `docker compose logs -f api`) |
| `docker compose down` | Para os serviços e mantém os dados |
| `docker compose down -v` | Para os serviços e apaga o banco |

**Sem internet:** com internet, rode antes `docker pull maven:3.9.11-eclipse-temurin-21 eclipse-temurin:21-jre-alpine`, `docker compose pull banco` e `docker compose build`. Depois disso, `docker compose up` (sem `--build`) sobe offline.

**Configuração.** Os valores padrão do Compose servem só para desenvolvimento local. Para alterá-los, copie `.env.example` para `.env`.

| Variável | Uso | Padrão |
| --- | --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Banco | `chamados` / `chamados` / `chamados_local` |
| `API_PORT` | Porta da API no host | `8080` |
| `JWT_SECRET` | Chave de assinatura do JWT (mínimo 32 caracteres) | chave de desenvolvimento |
| `JWT_EXPIRACAO_MS` | Validade do token | `3600000` (1 hora) |

<details>
<summary>Executar sem Docker</summary>

Requer Java 21 e um PostgreSQL com o banco já criado.

```bash
export DB_URL=jdbc:postgresql://localhost:5432/chamados
export DB_USERNAME=seu_usuario
export DB_PASSWORD=sua_senha
export JWT_SECRET=uma-chave-local-com-pelo-menos-32-caracteres
./mvnw spring-boot:run
```

</details>

## Credenciais de teste

Usuários criados pelas migrations. Todos usam a senha fictícia **`senha123`**, apenas para desenvolvimento.

| Perfil | Email | Id | Observação |
| --- | --- | :-: | --- |
| ADMIN | `admin@ifrn.edu.br` | 5 | Administrador |
| SOLICITANTE | `ana@ifrn.edu.br` | 1 | Ana Silva |
| SOLICITANTE | `bruno@ifrn.edu.br` | 2 | Bruno Souza |
| TECNICO | `carlos@ifrn.edu.br` | 3 | Carlos Lima, setor COTIC |
| TECNICO | `daniela@ifrn.edu.br` | 4 | Daniela Santos, setor Manutenção |

Setores: 1 COTIC e 2 Manutenção. Categorias: 1 Redes e Internet e 2 Equipamentos de TI (COTIC); 3 Infraestrutura e 4 Instalações Elétricas (Manutenção).

## Autenticação

Apenas `POST /auth/registrar` e `POST /auth/login` são públicos. As demais rotas exigem o token no cabeçalho `Authorization: Bearer <token>`.

```bash
curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"ana@ifrn.edu.br","senha":"senha123"}'
```

```json
{"token":"eyJhbGciOiJIUzI1NiJ9...","tipo":"Bearer","expiraEmSegundos":3600}
```

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"ana@ifrn.edu.br","senha":"senha123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl http://localhost:8080/categorias -H "Authorization: Bearer $TOKEN"   # 200
curl -i http://localhost:8080/categorias                                  # 401
```

- **Token:** JWT HS256 com `sub` (email), `perfil`, `iat` e `exp`. O payload é só codificado em Base64URL, não criptografado, por isso nunca leva a senha. A assinatura usa a chave `JWT_SECRET`.
- **Cadastro público:** `POST /auth/registrar` cria sempre um `SOLICITANTE`; um campo `tipo` enviado no corpo é ignorado. Técnicos e administradores são criados pelo ADMIN em `POST /usuarios`.
- **Login:** senha errada e email inexistente recebem a mesma resposta (401), para não revelar quais emails existem. Usuário desativado recebe 403, mas só depois de acertar a senha.
- **Sem estado:** não há sessão nem cookie, por isso o CSRF está desabilitado. Token ausente, inválido ou expirado → **401**; autenticado sem permissão → **403**.

## Endpoints

| Método | Caminho | Perfil | Descrição |
| --- | --- | --- | --- |
| POST | `/auth/registrar` | público | Cadastro de solicitante (201) |
| POST | `/auth/login` | público | Login; devolve o JWT |
| GET | `/usuarios/me` | autenticado | Dados do usuário logado |
| GET | `/setores`, `/setores/{id}`, `/setores/{id}/categorias` | autenticado | Consulta de setores e suas categorias |
| POST · PUT · DELETE | `/setores`, `/setores/{id}` | ADMIN | Cadastro de setores |
| GET | `/categorias`, `/categorias/{id}` | autenticado | Consulta de categorias |
| POST · PUT · DELETE | `/categorias`, `/categorias/{id}` | ADMIN | Cadastro de categorias |
| GET · POST · PUT | `/usuarios`, `/usuarios/{id}` | ADMIN | Gestão de usuários; no PUT, senha ausente mantém a atual |
| PATCH | `/usuarios/{id}/desativar` | ADMIN | Desativa um técnico |
| GET | `/usuarios/{id}/chamados` | ADMIN | Chamados de um solicitante ou técnico |
| POST | `/chamados` | SOLICITANTE | Abre um chamado (201) |
| GET | `/chamados`, `/chamados/{id}` | autenticado | Lista ou detalha, conforme a visibilidade do perfil |
| PATCH | `/chamados/{id}/assumir` | TECNICO | Técnico do setor assume (sem corpo) |
| PATCH | `/chamados/{id}/resolver` | TECNICO | Técnico atribuído resolve: `{"solucao":"..."}` |
| PATCH | `/chamados/{id}/cancelar` | SOLICITANTE | Dono cancela chamado aberto (sem corpo) |
| POST | `/chamados/{id}/interacoes` | SOLICITANTE, TECNICO | Mensagem no chamado: `{"texto":"..."}` |

A autorização tem duas camadas: regras por URL na `SecurityFilterChain`, avaliadas antes do controller, e `@PreAuthorize` nas ações do `ChamadoController`. Quem é o dono de cada chamado é verificado no `ChamadoService` (veja as regras abaixo).

O detalhe de um chamado retorna `{ "chamado": {...}, "interacoes": [...] }`, com as interações em ordem cronológica.

## Regras de negócio

1. Só solicitantes abrem chamados. O chamado começa `ABERTO`, sem técnico, com prioridade padrão `MEDIA`.
2. Só um técnico do setor da categoria assume um chamado `ABERTO`, que passa a `EM_ATENDIMENTO`.
3. Só o técnico atribuído resolve, e a solução é obrigatória. O chamado passa a `RESOLVIDO` e ganha `dataFechamento`.
4. Só o solicitante dono cancela, e apenas enquanto o chamado está `ABERTO`.
5. Chamados `RESOLVIDO` e `CANCELADO` não aceitam transições nem interações.
6. Interagem apenas o solicitante e o técnico atribuído. O solicitante pode interagir antes de o chamado ser assumido.
7. **Visibilidade:** o ADMIN vê todos os chamados; o SOLICITANTE, só os próprios; o TECNICO, só os do seu setor. Em `GET /chamados` o filtro do perfil sempre se sobrepõe ao que vier na query string.
8. Setores e categorias com vínculos não podem ser excluídos. Categorias com chamados não mudam de setor, e usuários com chamados não mudam de tipo nem de setor.
9. Técnicos são desativados em vez de excluídos, para preservar o histórico. O técnico desativado não consegue entrar, e tokens que ele já tinha deixam de valer.

Transições possíveis: `ABERTO → EM_ATENDIMENTO → RESOLVIDO` e `ABERTO → CANCELADO`.

**403 ou 409:** a resposta é **403** quando o chamado não pertence ao usuário (ver, cancelar, resolver ou interagir no chamado de outro). Essa checagem vem antes da de status, para não revelar nada sobre o chamado. A resposta é **409** para violações de regra de negócio: transição inválida, solução vazia ou técnico de outro setor tentando assumir.

## Paginação, filtros e erros

Coleções aceitam `page` (padrão 0), `size` (padrão 10, máximo 50) e `sort=campo,asc|desc`. Campo de ordenação desconhecido ou paginação inválida → 400.

```json
{"itens":[],"numeroPagina":0,"tamanhoPagina":10,"totalElementos":0,"totalPaginas":0}
```

| Recurso | Filtros |
| --- | --- |
| `/setores` | `nome` |
| `/categorias` | `nome`, `setorId` |
| `/usuarios` | `nome`, `tipo`, `setorId` |
| `/chamados` | `status`, `prioridade`, `setorId`, `categoriaId`, `solicitanteId`, `tecnicoId`, `dataInicio`, `dataFim` |
| `/usuarios/{id}/chamados` | `status` |

Os filtros são opcionais e combináveis. `nome` busca por trecho, sem diferenciar maiúsculas. As datas usam `yyyy-MM-dd`, se aplicam a `dataAbertura` e incluem o dia final inteiro.

```http
GET /chamados?status=ABERTO&setorId=1&prioridade=ALTA&page=0&size=10&sort=dataAbertura,desc
```

Todas as respostas de erro seguem o mesmo formato, sem stack trace:

```json
{"timestamp":"2026-10-30T10:00:00","status":409,"mensagem":"Técnico não pertence ao setor responsável","caminho":"/chamados/1/assumir"}
```

| Status | Quando |
| --- | --- |
| 400 | Validação, JSON malformado, enum, data ou parâmetro inválido |
| 401 | Token ausente, inválido ou expirado; login com credenciais inválidas |
| 403 | Sem permissão para a rota ou o recurso; login de usuário desativado |
| 404 | Recurso inexistente |
| 409 | Regra de negócio, duplicidade (email, sigla) ou vínculo que impede a exclusão |
| 500 | Falha inesperada, com mensagem genérica |

## Arquitetura

O código é organizado por funcionalidade; cada pasta tem suas camadas (`controller`, `dto`, `mapper`, `model`, `repository`, `service`).

```text
br/edu/ifrn/chamados/
├── auth/        controller, dto, exception, security (filtro JWT, handlers 401/403), service (AuthService, TokenService)
├── chamado/     controller, dto, mapper, model, repository, service, specification
├── categoria/   controller, dto, mapper, model, repository, service
├── setor/       controller, dto, mapper, model, repository, service
├── usuario/     controller, dto, mapper, model, repository, service (UsuarioService, UsuarioDetailsService)
├── comum/       exception (tratador global), mapper (TextoMapper), paginacao, specification
└── config/      SecurityConfig, ConfiguracaoWeb
```

| Camada | Responsabilidade |
| --- | --- |
| `controller` | Rotas HTTP, validação de entrada e status de resposta |
| `dto` | Contratos de entrada e saída (`record`) |
| `mapper` | Conversão entre entidade e DTO (MapStruct) |
| `service` | Regras de negócio e transações |
| `repository` | Persistência com Spring Data JPA |
| `model` | Entidades e enums |
| `specification` | Filtros dinâmicos e combináveis |

**Fluxo de segurança.** O `JwtAuthenticationFilter` lê o cabeçalho `Authorization`, valida o token com o `TokenService` e carrega o usuário pelo `UsuarioDetailsService`. Se o usuário estiver ativo, o filtro o coloca no `SecurityContextHolder`, e os controllers o recebem com `@AuthenticationPrincipal`. Os handlers de 401 e 403 respondem no mesmo formato JSON do restante da API.

**MapStruct.** Os mappers são interfaces `@Mapper` na pasta `mapper/` de cada funcionalidade. A implementação (`*MapperImpl`) é gerada durante a compilação em `target/generated-sources/annotations/`. As respostas achatam os relacionamentos (`categoriaNome`, `setorNome`, `solicitanteNome`) e nunca expõem a senha. Campos que dependem de regra de negócio (status, datas, solicitante, técnico) são preenchidos pelo service. Com `unmappedTargetPolicy = ERROR`, a compilação falha se algum campo ficar sem mapeamento.

Alterações de estado do chamado usam bloqueio pessimista, para que duas ações simultâneas não façam transições incompatíveis.

## Banco de dados

| Migration | Conteúdo |
| --- | --- |
| `V1__criar_tabelas.sql` | Tabelas, constraints, índices e chaves estrangeiras |
| `V2__inserir_dados_iniciais.sql` | Setores, categorias e usuários de exemplo |
| `V3__adicionar_autenticacao_usuarios.sql` | Colunas `senha` (BCrypt) e `ativo`, perfil `ADMIN` |
| `V4__inserir_admin.sql` | Administrador inicial |

O Hibernate roda com `ddl-auto=validate`: ele só confere se as entidades batem com o esquema, e quem altera o esquema é o Flyway. Uma migration já aplicada não deve ser editada, porque o Flyway compara o checksum e a aplicação deixa de subir. Correções vão em uma nova versão.

## Coleção de requisições

A coleção percorre o fluxo completo e pode ser executada de cima a baixo sem edições: os tokens e os ids são guardados automaticamente em variáveis.

| Arquivo | Ferramenta | Como o token é guardado |
| --- | --- | --- |
| [requisicoes.http](requisicoes.http) | IntelliJ IDEA (*Run All Requests in File*) | `> {% client.global.set("tokenSolicitante", response.body.token); %}` |
| [sistema-chamados.postman_collection.json](sistema-chamados.postman_collection.json) | Postman (*Run collection*) ou `npx newman run` | `pm.collectionVariables.set("tokenSolicitante", pm.response.json().token)` |
| [sistema-chamados.insomnia.json](sistema-chamados.insomnia.json) | Insomnia (*Import*) | Encadeamento nativo *Response → Body Attribute* (`$.token`, `$.id`) |

No VS Code (REST Client), use requisições nomeadas: `# @name login` e depois `{{login.response.body.token}}`.

**Ordem:** registrar solicitante → login → abrir chamado → login do técnico da COTIC → assumir → interações do solicitante e do técnico → resolver → casos negados (sem token 401, solicitante em `POST /setores` 403, chamado de outro solicitante 403, senha errada 401) → extras (técnico de outro setor assumindo 409, cancelamento, visões por perfil, ADMIN, validações).

Se a coleção for repetida no mesmo banco, só o cadastro do passo 1 muda: responde 409, porque o email já existe.

## Testes

```bash
./mvnw clean verify
```

Os testes unitários (Mockito), de controller (`@WebMvcTest`) e de mapper rodam sem banco. São os mesmos testes executados no build do Docker.

Os testes de integração (`*IT`) usam um PostgreSQL real e dedicado:

```bash
docker run -d --name chamados-testes -e POSTGRES_DB=chamados_teste \
  -e POSTGRES_PASSWORD=testes_local -p 127.0.0.1:55432:5432 postgres:17-alpine
TEST_DB_PASSWORD=testes_local ./mvnw -Pintegracao verify
docker rm -f chamados-testes
```

Variáveis aceitas: `TEST_DB_URL` (padrão `jdbc:postgresql://localhost:55432/chamados_teste`), `TEST_DB_USERNAME`, `TEST_DB_PASSWORD` e `TEST_JWT_SECRET`.
