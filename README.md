# Sistema de Chamados — IFRN

## 1. Apresentação

API REST para registrar e acompanhar solicitações de suporte do IFRN. Projeto acadêmico individual com Java 21 e Spring Boot 4.1.2.

## 2. Objetivo

Encaminhar problemas ao setor responsável pela categoria, permitindo que um técnico assuma, converse com o solicitante e registre a solução. Não há autenticação: os IDs de quem executa cada ação são enviados no corpo da requisição. Os dados iniciais são fictícios.

## 3. Tecnologias

Java 21, Maven, Spring Boot 4.1.2, Spring MVC, Spring Data JPA, Spring Security, JWT (jjwt), Bean Validation, PostgreSQL, Flyway, Lombok, JUnit 5, Mockito e Docker Compose. A imagem de execução usa JRE 21 e usuário sem privilégios de root.

## 4. Arquitetura em camadas

O código fica em `src/main/java/br/edu/ifrn/chamados` e é **organizado por funcionalidade**: cada assunto do domínio (`setor`, `categoria`, `usuario`, `chamado`) tem sua própria pasta e, dentro dela, as camadas `controller`, `dto`, `mapper`, `model`, `repository` e `service`. Assim, tudo o que pertence a uma funcionalidade fica junto, e cada camada continua isolada em um pacote próprio. O que é compartilhado entre funcionalidades fica em `comum`, e a configuração da aplicação fica em `config`.

```text
br/edu/ifrn/chamados/
├── SistemaChamadosApplication.java
├── config/                 ConfiguracaoWeb, SecurityConfig
├── auth/
│   ├── controller/         AuthController
│   ├── dto/                RegistrarRequest, LoginRequest, TokenResponse
│   ├── exception/          TokenInvalidoException
│   ├── security/           JwtAuthenticationFilter, JwtAuthenticationEntryPoint,
│   │                       JwtAccessDeniedHandler, RespostaErroJson
│   └── service/            AuthService, TokenService
├── comum/
│   ├── exception/          ErroResposta, RecursoNaoEncontradoException,
│   │                       RegraNegocioException, TratadorGlobalException
│   ├── mapper/             TextoMapper
│   ├── paginacao/          PaginaResposta, Paginacao
│   └── specification/      Filtros
├── setor/
│   ├── controller/         SetorController
│   ├── dto/                SetorRequest, SetorResponse
│   ├── mapper/             SetorMapper
│   ├── model/              Setor
│   ├── repository/         SetorRepository
│   └── service/            SetorService
├── categoria/
│   ├── controller/         CategoriaController
│   ├── dto/                CategoriaRequest, CategoriaResponse
│   ├── mapper/             CategoriaMapper
│   ├── model/              Categoria
│   ├── repository/         CategoriaRepository
│   └── service/            CategoriaService
├── usuario/
│   ├── controller/         UsuarioController
│   ├── dto/                UsuarioRequest, UsuarioResponse
│   ├── mapper/             UsuarioMapper
│   ├── model/              Usuario, TipoUsuario
│   ├── repository/         UsuarioRepository
│   └── service/            UsuarioService, UsuarioDetailsService
└── chamado/
    ├── controller/         ChamadoController
    ├── dto/                ChamadoRequest, ChamadoResponse, ChamadoDetalheResponse,
    │                       ChamadoFiltro, ResolverRequest, InteracaoRequest,
    │                       InteracaoResponse
    ├── mapper/             ChamadoMapper, InteracaoMapper
    ├── model/              Chamado, Interacao, Prioridade, StatusChamado
    ├── repository/         ChamadoRepository, InteracaoRepository
    ├── service/            ChamadoService
    └── specification/      ChamadoSpecification
```

| Camada | Responsabilidade |
| --- | --- |
| `controller` | Rotas HTTP, validação de entrada e códigos de resposta |
| `dto` | Contratos de entrada e resposta (`record`) |
| `mapper` | Conversão entre entidade e DTO com MapStruct |
| `service` | Regras de negócio e transações |
| `repository` | Persistência com Spring Data JPA |
| `model` | Entidades, relacionamentos e enums da funcionalidade |
| `specification` | Filtros opcionais e combináveis (`Filtros` genéricos em `comum`, `ChamadoSpecification` em `chamado`) |
| `comum/exception` | Exceções próprias e tratamento uniforme de erros |
| `comum/mapper` | Normalizações de texto (`aparar`, `maiusculo`, `minusculo`) usadas pelos mappers |
| `comum/paginacao` | Resposta paginada e validação de ordenação/tamanho de página |
| `auth` | Cadastro e login públicos, emissão e validação do token JWT, filtro JWT e respostas 401/403 |
| `config` | Validação dos parâmetros de paginação e configuração do Spring Security |

Os enums ficam no `model` da funcionalidade a que pertencem. `Interacao` fica em `chamado` porque só existe ligada a um chamado. Os testes em `src/test/java` espelham a mesma estrutura.

Entidades não são serializadas nas respostas: toda conversão entre entidade e DTO é feita pelos mappers MapStruct (`@Mapper(componentModel = "spring")`), cuja implementação é gerada na compilação em `target/generated-sources/annotations/`. Os mappers só copiam o que o cliente pode definir; status, datas, solicitante, técnico e demais campos de regra de negócio são preenchidos pelo service. Operações de escrita são transacionais. Alterações de estado do chamado e novas interações usam bloqueio pessimista na linha do chamado, evitando que duas ações simultâneas executem transições incompatíveis.

**Autenticação (base).** `Usuario` implementa `UserDetails`: o *username* é o email, a senha é o hash BCrypt, a authority é `ROLE_` + tipo (`ROLE_ADMIN`, `ROLE_SOLICITANTE`, `ROLE_TECNICO`) e `isEnabled()` reflete `ativo`, de modo que usuário desativado não entra. `UsuarioDetailsService` carrega o usuário com `findByEmailIgnoreCase`, que usa `@EntityGraph` para trazer o setor junto: o setor é LAZY e, com `open-in-view=false`, acessá-lo depois da consulta lançaria `LazyInitializationException`. `SecurityConfig` expõe o `PasswordEncoder` BCrypt e o `AuthenticationManager` usado no login.

**Token JWT.** `TokenService.gerarToken` emite um JWT HS256 com `sub` (email), `perfil` (tipo do usuário), `iat` e `exp`; `extrairEmail` valida assinatura e expiração e lança `TokenInvalidoException` se o token for malformado, adulterado, assinado com outra chave ou expirado. O payload é apenas Base64URL, não criptografado, por isso nunca leva a senha. A chave vem de `JWT_SECRET` (mínimo de 32 caracteres, sem valor padrão no `application.properties`) e a validade de `JWT_EXPIRACAO_MS` (padrão de 1 hora). O algoritmo é fixado em HS256; sem isso o jjwt escolheria HS384 ou HS512 conforme o tamanho da chave.

**Cadastro e login.** `POST /auth/registrar` cria **sempre** um `SOLICITANTE` sem setor: `RegistrarRequest` não tem campo `tipo`, então um `"tipo": "ADMIN"` no corpo é ignorado (proteção contra *overposting*). O cadastro reaproveita o `UsuarioService`, com a mesma checagem de email duplicado (409), normalização e senha em BCrypt, e responde 201 com `UsuarioResponse`, sem a senha. `POST /auth/login` chama o `AuthenticationManager`, que carrega o usuário pelo `UserDetailsService`, compara a senha com `PasswordEncoder.matches` e confere `isEnabled()`; se der certo, responde 200 com `{token, tipo: "Bearer", expiraEmSegundos}`. Senha errada e email inexistente recebem a mesma resposta, **401** "Email ou senha inválidos", para não revelar quais emails estão cadastrados. Por padrão o Spring confere `isEnabled()` **antes** da senha, o que denunciaria que uma conta desativada existe; o `DaoAuthenticationProvider` da `SecurityConfig` inverte essa ordem, então só quem acerta a senha recebe **403** "Usuário desativado".

**Como uma requisição passa pela segurança.** A API é *stateless* (`SessionCreationPolicy.STATELESS`): não há sessão nem cookie, e cada requisição traz `Authorization: Bearer <token>`. Por isso o CSRF, que depende de o navegador enviar cookies sozinho, fica desabilitado.
1. A requisição entra na `SecurityFilterChain`.
2. `JwtAuthenticationFilter` (`OncePerRequestFilter`) lê o cabeçalho `Authorization`.
3. Se o token for válido e o usuário estiver ativo, o filtro carrega o usuário pelo `UserDetailsService` e coloca a autenticação no `SecurityContextHolder`.
4. Sem token, ou com token inválido ou expirado, o filtro não autentica e segue adiante; a regra `authenticated()` barra a requisição e o `JwtAuthenticationEntryPoint` responde **401**.
5. Autenticado sem permissão, o `JwtAccessDeniedHandler` responde **403**.

Os dois handlers escrevem o mesmo `ErroResposta` em JSON do restante da API. O filtro não é `@Component` de propósito: o Spring Boot registraria qualquer bean `Filter` também como filtro de servlet, e ele rodaria duas vezes; a instância é criada na `SecurityConfig`. Só `/auth/**` é público; as regras por perfil estão na seção 7.

## 5. Entidades e relacionamentos

- **Setor**: nome, sigla única; possui categorias e técnicos.
- **Categoria**: nome, descrição e setor obrigatório; possui chamados.
- **Usuario**: nome, email único, matrícula, senha, tipo (`ADMIN`, `SOLICITANTE` ou `TECNICO`), setor e indicador `ativo`. Técnicos exigem setor válido; solicitantes e administradores podem não possuir setor. A senha (8 a 72 caracteres) é obrigatória ao criar; ao atualizar, se vier ausente ou vazia, a senha atual é mantida. Ela é gravada como hash BCrypt e nunca aparece nas respostas. `ativo` existe para desativar técnicos sem apagá-los, preservando o histórico dos chamados: só técnicos podem ser desativados (`PATCH /usuarios/{id}/desativar`), e o técnico desativado não consegue logar nem usar um token que já tinha.
- **Chamado**: título, descrição, local, prioridade, status, datas e solução; possui solicitante, categoria, técnico opcional e interações.
- **Interacao**: texto, data/hora, chamado e autor obrigatórios.

Enums são persistidos como texto. Chaves estrangeiras não têm exclusão em cascata. Emails são normalizados para minúsculas e siglas para maiúsculas; índices únicos também protegem contra duplicidade sem diferenciar caixa.

Dados iniciais de um banco novo:

| Recurso | IDs |
| --- | --- |
| Setores | 1: COTIC; 2: Manutenção (`MANUT`) |
| Categorias | 1: Redes e Internet; 2: Equipamentos de TI (COTIC); 3: Infraestrutura; 4: Instalações Elétricas (Manutenção) |
| Solicitantes | 1: Ana Silva; 2: Bruno Souza |
| Técnicos | 3: Carlos Lima (COTIC); 4: Daniela Santos (Manutenção) |
| Administrador | 5: Administrador (`admin@ifrn.edu.br`, matrícula `ADMIN001`) |

Todos os usuários iniciais usam a senha fictícia `senha123`, gravada como hash BCrypt pelas migrations. Use-a somente em desenvolvimento.

## 6. Regras de negócio

**Quem executa cada ação é o usuário do token**, nunca um id enviado pelo cliente. Os DTOs de entrada de chamado não têm id de usuário (`solicitanteId`, `tecnicoId` e `autorId` saíram; `assumir` e `cancelar` não têm corpo), e um id enviado mesmo assim é ignorado. O token é assinado pela API, então o email dentro dele é confiável. O controller recebe o usuário com `@AuthenticationPrincipal`, que lê o `SecurityContextHolder` preenchido pelo filtro JWT, e só o repassa ao `ChamadoService`, onde ficam as decisões.

1. Somente solicitantes abrem chamados; o solicitante é o usuário logado. O status inicial é `ABERTO`, a abertura é automática, a prioridade padrão é `MEDIA` e o técnico começa sem atribuição.
2. Somente técnico do setor da categoria assume chamado `ABERTO`, passando a `EM_ATENDIMENTO`. A regra está em `ChamadoService.assumir`.
3. Somente o técnico atribuído resolve chamado `EM_ATENDIMENTO`, com solução preenchida. A resolução registra `dataFechamento`.
4. Somente o próprio solicitante cancela chamado `ABERTO`. O cancelamento também registra `dataFechamento`.
5. Chamados `RESOLVIDO` e `CANCELADO` não aceitam alterações, novas transições nem interações.
6. Somente o solicitante e o técnico atribuído podem interagir. O solicitante pode interagir antes da atribuição.
7. Categorias e setores com chamados não podem ser excluídos. Um setor também não pode ser excluído enquanto possuir categorias ou usuários.
8. Para preservar os vínculos, categorias com chamados não podem mudar de setor; usuários com chamados não podem mudar de tipo ou setor. Nome, descrição e demais dados cadastrais continuam editáveis.
9. **Visibilidade:** o ADMIN vê qualquer chamado; o SOLICITANTE só os próprios; o TECNICO só os de categorias do seu setor. Em `GET /chamados` o filtro do perfil é **forçado** e substitui o que vier na query string (o solicitante sempre recebe `solicitanteId` = ele mesmo; o técnico, `setorId` = seu setor); o ADMIN usa os filtros livremente. `GET /usuarios/{id}/chamados` é só do ADMIN.

Transições exclusivas: `ABERTO → EM_ATENDIMENTO → RESOLVIDO` e `ABERTO → CANCELADO`. Formatos e tamanhos inválidos retornam **400**.

**403 × 409 nos chamados.**
- **403** quando o chamado "não é seu": solicitante que não é o dono (ver, cancelar, interagir), técnico de outro setor vendo o chamado, quem não é o técnico atribuído tentando resolver, quem não participa tentando interagir. Essa checagem vem **antes** da de status, para não revelar nada do chamado a quem não tem acesso.
- **409** para regras de negócio: status que não permite a transição, solução vazia e, como na v1, **técnico de outro setor tentando assumir**. Assumir é justamente pegar um chamado que ainda não é de ninguém, então a recusa é uma regra sobre o setor responsável, não sobre posse.

## 7. Endpoints

Apenas `/auth/registrar` e `/auth/login` são públicos. Todas as demais rotas exigem `Authorization: Bearer <token>`; sem token válido a resposta é **401**, e sem o perfil exigido a resposta é **403**.

### Permissões por perfil

| Endpoint | ADMIN | SOLICITANTE | TECNICO |
| --- | :-: | :-: | :-: |
| `POST /auth/registrar`, `POST /auth/login` | público | público | público |
| `GET /usuarios/me` | ✅ | ✅ | ✅ |
| `GET /setores/**`, `GET /categorias/**` | ✅ | ✅ | ✅ |
| `POST/PUT/DELETE /setores/**`, `/categorias/**` | ✅ | ❌ | ❌ |
| `POST /usuarios`, `PUT /usuarios/{id}`, `PATCH /usuarios/{id}/desativar`, `GET /usuarios/**` | ✅ | ❌ | ❌ |
| `POST /chamados` | ❌ | ✅ | ❌ |
| `GET /chamados`, `GET /chamados/{id}` | ✅ | ✅ | ✅ |
| `PATCH /chamados/{id}/assumir`, `/resolver` | ❌ | ❌ | ✅ |
| `PATCH /chamados/{id}/cancelar` | ❌ | ✅ | ❌ |
| `POST /chamados/{id}/interacoes` | ❌ | ✅ | ✅ |

O `GET` de setores e categorias é liberado para todos os autenticados porque o solicitante precisa ver as categorias para abrir um chamado. A tabela trata só do **perfil**; as regras de **dono do recurso** (seção 6) ficam no `ChamadoService`.

A autorização tem duas camadas:
- **Regras por URL** na `SecurityFilterChain`, avaliadas no filtro, antes de chegar ao controller. Vale a primeira que bater, por isso vão da mais específica para a mais genérica: `GET /usuarios/me` é liberado antes da regra que reserva `/usuarios/**` ao ADMIN, e `GET /setores/**` antes da regra que reserva o resto de `/setores/**`.
- **`@PreAuthorize`** nos métodos do `ChamadoController` (`assumir`, `resolver`, `cancelar`, `interagir`), habilitado por `@EnableMethodSecurity` e aplicado por proxy AOP. O `AccessDeniedException` que ele lança é tratado pelo `TratadorGlobalException` como 403 JSON.

Em ambos, `hasRole("TECNICO")` procura a authority `ROLE_TECNICO`, que vem de `Usuario.getAuthorities()` (`"ROLE_" + tipo`).

### Rotas

| Método | Caminho | Ação |
| --- | --- | --- |
| POST | `/auth/registrar` | Cadastro público; cria sempre um `SOLICITANTE` (201) |
| POST | `/auth/login` | Login com email e senha; devolve o JWT (200) |
| POST | `/setores` | Criar setor |
| GET | `/setores` | Listar; filtro `nome` |
| GET | `/setores/{id}` | Consultar setor |
| PUT | `/setores/{id}` | Atualizar setor |
| DELETE | `/setores/{id}` | Excluir setor sem vínculos |
| GET | `/setores/{id}/categorias` | Categorias paginadas do setor |
| POST | `/categorias` | Criar categoria |
| GET | `/categorias` | Listar; filtros `nome`, `setorId` |
| GET | `/categorias/{id}` | Consultar categoria |
| PUT | `/categorias/{id}` | Atualizar categoria |
| DELETE | `/categorias/{id}` | Excluir categoria sem chamados |
| POST | `/usuarios` | Criar usuário |
| GET | `/usuarios` | Listar; filtros `nome`, `tipo`, `setorId` |
| GET | `/usuarios/{id}` | Consultar usuário |
| PUT | `/usuarios/{id}` | Atualizar usuário; senha ausente ou vazia mantém a atual |
| PATCH | `/usuarios/{id}/desativar` | Desativar técnico (ADMIN) |
| GET | `/usuarios/me` | Dados do usuário logado |
| GET | `/usuarios/{id}/chamados` | Chamados do solicitante ou técnico; filtro `status` (ADMIN) |
| POST | `/chamados` | Abrir chamado |
| GET | `/chamados` | Listar com filtros combinados |
| GET | `/chamados/{id}` | Detalhar chamado e histórico |
| PATCH | `/chamados/{id}/assumir` | Técnico logado assume (sem corpo) |
| PATCH | `/chamados/{id}/resolver` | Resolver com solução |
| PATCH | `/chamados/{id}/cancelar` | Solicitante dono cancela (sem corpo) |
| POST | `/chamados/{id}/interacoes` | Registrar interação |

O detalhe retorna `{ "chamado": {...}, "interacoes": [...] }`. Interações são ordenadas por data/hora e, em caso de empate, ID. As listagens e respostas de ações retornam os dados do chamado sem carregar seu histórico completo.

## 8. Como executar com Docker

Pré-requisitos: Docker Engine e Docker Compose. Não é preciso Java, Maven ou PostgreSQL instalados na máquina.

```bash
git clone https://github.com/Nathan1227n/ifrn-sistema-chamados-api.git
cd ifrn-sistema-chamados-api
docker compose up
```

A primeira execução compila a aplicação, executa os testes unitários e de controller e baixa as imagens. O banco precisa ficar saudável antes de a API iniciar. Após o log `Started SistemaChamadosApplication`, consulte:

```bash
curl http://localhost:8080/setores
```

Base da API: **http://localhost:8080**. Não há página web na raiz `/`; use os endpoints da tabela. Para reconstruir após mudar código: `docker compose up --build`. Para executar em segundo plano: `docker compose up -d --build`.

O Compose utiliza PostgreSQL 17 e volume persistente `dados_postgres`. O banco não publica uma porta no host. `docker compose down` encerra os serviços e mantém os dados. `docker compose down -v` apaga o banco local: use somente se quiser reiniciá-lo.

As credenciais padrão do Compose são exclusivamente locais. Para sobrescrever, copie `.env.example` para `.env` ou defina `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `API_PORT`, `JWT_SECRET` e `JWT_EXPIRACAO_MS` no ambiente. O Compose traz uma `JWT_SECRET` de desenvolvimento como padrão para `docker compose up` funcionar sem passo manual; troque-a em qualquer ambiente que não seja local. `.env` é ignorado pelo Git e pelo Docker build. Alterar essas variáveis não muda automaticamente as credenciais de um volume já inicializado.

Execução opcional com Java 21, Maven e PostgreSQL locais:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/chamados
export DB_USERNAME=seu_usuario
export DB_PASSWORD=sua_senha
export JWT_SECRET=uma-chave-local-com-pelo-menos-32-caracteres
./mvnw spring-boot:run
```

O banco deve existir; o Flyway cria as tabelas. `application.properties` não contém usuário, senha ou chave JWT fixos; sem `JWT_SECRET` a aplicação não sobe.

## 9. Exemplos de requisições

O arquivo [requisicoes.http](requisicoes.http) contém todos os endpoints e cenários válidos e inválidos. Abra-o no cliente HTTP do IntelliJ IDEA ou em extensão compatível. Execute as criações antes das ações que usam seus IDs.

Faça login (`POST /auth/login`) e envie o token em todas as chamadas. Quem executa cada ação é o dono do token.

```http
POST /chamados
Authorization: Bearer <token da Ana, solicitante>
Content-Type: application/json

{"titulo":"Projetor não funciona","descricao":"O projetor não liga.","local":"Sala 12","prioridade":"ALTA","categoriaId":2}
```

Com o ID retornado (exemplo: 1):

```http
PATCH /chamados/1/assumir
Authorization: Bearer <token do Carlos, técnico da COTIC>
```

```http
POST /chamados/1/interacoes
Authorization: Bearer <token do Carlos>
Content-Type: application/json

{"texto":"Vou verificar a fonte."}
```

```http
PATCH /chamados/1/resolver
Authorization: Bearer <token do Carlos>
Content-Type: application/json

{"solucao":"Projetor reparado."}
```

Para cancelar, abra outro chamado e envie `PATCH /chamados/{id}/cancelar`, sem corpo, com o token do solicitante dono, enquanto estiver `ABERTO`.

## 10. Paginação e filtros

Toda consulta de coleção aceita `page` (padrão **0**), `size` (padrão **10**, máximo **50**) e `sort=campo,asc|desc`. Tamanhos acima de 50 são limitados a 50; página negativa, tamanho menor que 1 ou valor não inteiro retorna 400. Campos desconhecidos de ordenação retornam 400. A ordenação recebe `id` como desempate estável; sem `sort`, usa `id,asc`.

Exemplo de estrutura:

```json
{"itens":[],"numeroPagina":0,"tamanhoPagina":10,"totalElementos":0,"totalPaginas":0}
```

Filtros são opcionais e combináveis. `nome` busca trecho sem distinguir maiúsculas e minúsculas. `tipo`, `status` e `prioridade` usam os valores exatos dos enums em maiúsculas.

`/chamados` aceita `status`, `prioridade`, `setorId`, `categoriaId`, `solicitanteId`, `tecnicoId`, `dataInicio` e `dataFim`. Para SOLICITANTE e TECNICO, o filtro do perfil prevalece sobre `solicitanteId` e `setorId` (seção 6).

```http
GET /chamados?status=ABERTO&setorId=1&prioridade=ALTA&page=0&size=10&sort=dataAbertura,desc
GET /chamados?dataInicio=2026-10-01&dataFim=2026-10-30
GET /usuarios/3/chamados?status=EM_ATENDIMENTO&page=0&size=10
```

Datas usam **yyyy-MM-dd**, sobre `dataAbertura`, do início de `dataInicio` até o início do dia seguinte a `dataFim` (exclusivo). Assim, todo o dia final está incluído, mesmo com frações de segundo. Datas/horas retornadas são locais, sem offset; A imagem Docker usa `America/Fortaleza`; na execução local, o horário segue o fuso da JVM. Intervalo invertido retorna 400.

Campos de ordenação: setores (`id`, `nome`, `sigla`); categorias (`id`, `nome`, `descricao`, `setor.id`); usuários (`id`, `nome`, `email`, `matricula`, `tipo`, `setor.id`); chamados (`id`, `titulo`, `descricao`, `local`, `prioridade`, `status`, `dataAbertura`, `dataFechamento`, `categoria.id`, `solicitante.id`, `tecnico.id`). Prioridades/status ordenam pelo texto persistido.

## 11. Tratamento de erros

- **200**: consultas, atualizações e transições.
- **201**: criação, abertura e interação; inclui `Location`.
- **204**: exclusão sem corpo.
- **400**: Bean Validation, JSON malformado, enum/parâmetro inválido.
- **401**: token ausente, inválido ou expirado; login com email ou senha inválidos.
- **403**: autenticado, mas sem permissão para o recurso; login de usuário desativado (com a senha correta).
- **404**: recurso inexistente.
- **409**: regras de negócio, email/sigla duplicados e conflitos de integridade.
- **405/415**: método ou tipo de conteúdo não suportado; **500**: falha inesperada com mensagem genérica.

Todos seguem o contrato abaixo, sem detalhes internos ou stack trace:

```json
{
  "timestamp":"2026-10-30T10:00:00",
  "status":409,
  "mensagem":"Técnico não pertence ao setor responsável",
  "caminho":"/chamados/1/assumir"
}
```

## 12. Flyway e migrations

`V1__criar_tabelas.sql` cria as cinco tabelas, constraints, índices e chaves estrangeiras. `V2__inserir_dados_iniciais.sql` cadastra 2 setores, 4 categorias e 4 usuários. `V3__adicionar_autenticacao_usuarios.sql` adiciona `senha` e `ativo` a `usuarios`, troca a constraint do tipo (`usuarios_tipo_check`, nome gerado pelo PostgreSQL na V1) por `ck_usuarios_tipo` aceitando `ADMIN` e preenche as senhas BCrypt antes de tornar a coluna obrigatória. `V4__inserir_admin.sql` cria o administrador inicial. Os arquivos iniciais estavam vazios e sem implementação de esquema no repositório inspecionado.

O Flyway executa migrations pendentes na inicialização. A tabela **flyway_schema_history** registra versão, descrição, data de instalação, execução bem-sucedida e **checksum** (uma assinatura do conteúdo da migration). Se o conteúdo de uma migration já aplicada mudar, seu checksum diverge e a validação do Flyway impede a inicialização.

Depois de aplicada em qualquer banco, uma migration deve permanecer imutável: faça correções em `V3__...sql`, `V4__...sql` etc. Não apague o histórico nem use `repair` para disfarçar alterações de esquema. Se já existirem migrations aplicadas fora deste repositório, confira seu histórico antes de usar estes arquivos.

`spring.jpa.hibernate.ddl-auto=validate` verifica o mapeamento das entidades sem criar ou alterar o esquema. `ddl-auto=update` não é recomendado para produção porque não oferece migrations revisáveis, histórico confiável ou controle explícito de transformações e perda de dados.

## 13. Como executar os testes

Testes de service (Mockito) e controller (`@WebMvcTest`), sem banco e sem Docker:

```bash
./mvnw test
./mvnw clean package
```

Também é possível usar `mvn` em vez de `./mvnw`. O build Docker executa esses mesmos testes.

Os testes de integração `*IT` preservam a verificação de carregamento do contexto e acrescentam persistência PostgreSQL real, validação Flyway/Hibernate, CRUD, histórico, transições, filtros combinados, datas e paginação. Usam um **banco exclusivo de testes**. Exemplo de banco descartável:

```bash
docker run -d --name chamados-testes \
  -e POSTGRES_DB=chamados_teste -e POSTGRES_PASSWORD=testes_local \
  -p 127.0.0.1:55432:5432 postgres:17-alpine
# Aguarde: docker exec chamados-testes pg_isready -U postgres -d chamados_teste
TEST_DB_PASSWORD=testes_local ./mvnw -Pintegracao verify
# Ao terminar:
docker rm -f chamados-testes
```

A configuração de teste aceita `TEST_DB_URL` (padrão `jdbc:postgresql://localhost:55432/chamados_teste`), `TEST_DB_USERNAME` (padrão `postgres`), `TEST_DB_PASSWORD` e `TEST_JWT_SECRET` (padrão: chave fictícia de teste). Use somente banco dedicado, nunca produção. Os casos de persistência são transacionais e revertidos ao final. Relatórios ficam em `target/surefire-reports` e `target/failsafe-reports`.
