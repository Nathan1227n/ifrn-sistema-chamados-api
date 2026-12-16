package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.chamado.dto.ChamadoRequest;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.chamado.model.StatusChamado;
import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.chamado.service.ChamadoService;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.repository.UsuarioRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integracao")
/**
 * Foco em persistência; as regras de acesso ficam em AutorizacaoIT e ChamadosUsuarioAutenticadoIT. Rotas de
 * cadastro usam um usuário fictício com os três perfis; as de chamados usam usuários reais do seed
 * ({@link #como(Long)}), porque o service recebe o usuário logado. Ids do seed: 1 e 2 solicitantes,
 * 3 técnico da COTIC, 4 técnica da Manutenção, 5 admin.
 */
@Transactional
@WithMockUser(roles = {"ADMIN", "SOLICITANTE", "TECNICO"})
class ApiPersistenciaIT {
    @Autowired MockMvc mvc;
    @Autowired ChamadoService servico;
    @Autowired ChamadoRepository chamados;
    @Autowired jakarta.persistence.EntityManager entidadeManager;
    @Autowired Flyway flyway;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository usuarios;

    private Usuario usuario(Long id) {
        return usuarios.findById(id).orElseThrow();
    }

    /** Executa a requisição autenticado como o usuário do seed com esse id. */
    private RequestPostProcessor como(Long id) {
        return user(usuario(id));
    }

    private Long abrir(Long solicitante, Long categoria, Prioridade prioridade) {
        return servico.abrir(new ChamadoRequest("Projetor não funciona", "Não liga", "Sala 12",
                prioridade, categoria), usuario(solicitante)).id();
    }

    @Test
    void migrationsValidasComDadosIniciaisEEntidadesCompativeis() {
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history where success", Integer.class)).isEqualTo(4);
        assertThat(jdbc.queryForObject("select count(*) from setores", Integer.class)).isGreaterThanOrEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from categorias", Integer.class)).isGreaterThanOrEqualTo(4);
        assertThat(jdbc.queryForObject("select count(*) from usuarios", Integer.class)).isGreaterThanOrEqualTo(5);
    }

    @Test
    void seedTemAdminESenhasEmBCrypt() {
        assertThat(jdbc.queryForObject("select tipo from usuarios where email = 'admin@ifrn.edu.br'", String.class))
                .isEqualTo("ADMIN");
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        List<String> senhas = jdbc.queryForList("select senha from usuarios where id <= 5", String.class);
        assertThat(senhas).hasSize(5).allSatisfy(senha -> {
            assertThat(senha).matches("^\\$2[aby]\\$.*");
            assertThat(encoder.matches("senha123", senha)).isTrue();
        });
        assertThat(senhas).doesNotHaveDuplicates();
    }

    @Test
    void fluxoCompletoComHistoricoCronologico() throws Exception {
        Long id = abrir(1L, 2L, null);
        mvc.perform(patch("/chamados/{id}/assumir", id).with(como(3L)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"))
                .andExpect(jsonPath("$.tecnicoId").value(3));
        mvc.perform(post("/chamados/{id}/interacoes", id).with(como(1L)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"Ainda não liga\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.autorId").value(1));
        mvc.perform(post("/chamados/{id}/interacoes", id).with(como(3L)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"Iniciando reparo\"}"))
                .andExpect(status().isCreated());
        mvc.perform(patch("/chamados/{id}/resolver", id).with(como(3L)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"solucao\":\"Fonte substituída\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVIDO"))
                .andExpect(jsonPath("$.dataFechamento").exists());
        entidadeManager.clear();
        mvc.perform(get("/chamados/{id}", id).with(como(1L))).andExpect(status().isOk())
                .andExpect(jsonPath("$.chamado.solucao").value("Fonte substituída"))
                .andExpect(jsonPath("$.interacoes.length()").value(2))
                .andExpect(jsonPath("$.interacoes[0].texto").value("Ainda não liga"))
                .andExpect(jsonPath("$.interacoes[1].autorId").value(3))
                .andExpect(jsonPath("$.interacoes[0].dataHora").exists());
        mvc.perform(post("/chamados/{id}/interacoes", id).with(como(1L)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"texto\":\"Novo texto\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void aberturaRetorna201ELocation() throws Exception {
        mvc.perform(post("/chamados").with(como(1L)).contentType(MediaType.APPLICATION_JSON).content("""
                {"titulo":"Projetor", "descricao":"Não liga", "local":"Sala 12", "categoriaId":2}
                """))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("ABERTO")).andExpect(jsonPath("$.prioridade").value("MEDIA"))
                .andExpect(jsonPath("$.tecnicoId").isEmpty()).andExpect(jsonPath("$.solicitanteId").value(1))
                .andExpect(jsonPath("$.categoriaNome").isNotEmpty());
    }

    @Test
    void filtrosCombinadosEPaginacaoDeChamados() throws Exception {
        Long primeiro = abrir(1L, 1L, Prioridade.ALTA);
        Long segundo = abrir(1L, 1L, Prioridade.ALTA);
        abrir(2L, 3L, Prioridade.BAIXA);
        mvc.perform(get("/chamados?status=ABERTO&setorId=1&prioridade=ALTA&categoriaId=1&solicitanteId=1&page=0&size=1&sort=id,desc").with(como(5L)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].id").value(segundo))
                .andExpect(jsonPath("$.numeroPagina").value(0)).andExpect(jsonPath("$.tamanhoPagina").value(1))
                .andExpect(jsonPath("$.totalElementos").value(2)).andExpect(jsonPath("$.totalPaginas").value(2));
        mvc.perform(get("/chamados?status=ABERTO&setorId=1&prioridade=ALTA&page=1&size=1&sort=id,desc").with(como(5L)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].id").value(primeiro));
    }

    @Test
    void filtroPorTecnicoEPorUsuario() throws Exception {
        Long id = abrir(1L, 1L, Prioridade.ALTA);
        abrir(2L, 1L, null);
        servico.assumir(id, usuario(3L));
        mvc.perform(get("/chamados?tecnicoId=3&status=EM_ATENDIMENTO").with(como(5L)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/usuarios/1/chamados?status=EM_ATENDIMENTO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].id").value(id))
                .andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/usuarios/3/chamados?status=EM_ATENDIMENTO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].id").value(id));
        mvc.perform(get("/usuarios/4/chamados")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(0));
    }

    @Test
    void intervaloIncluiTodoODiaFinal() throws Exception {
        Long id = abrir(1L, 1L, null);
        Chamado chamado = chamados.findById(id).orElseThrow();
        chamado.setDataAbertura(LocalDateTime.of(2026, 10, 30, 23, 59, 59, 999000000));
        chamados.saveAndFlush(chamado);
        Long outroId = abrir(1L, 1L, null);
        Chamado outro = chamados.findById(outroId).orElseThrow();
        outro.setDataAbertura(LocalDateTime.of(2026, 10, 31, 0, 0));
        chamados.saveAndFlush(outro);
        mvc.perform(get("/chamados?dataInicio=2026-10-30&dataFim=2026-10-30").with(como(5L)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(id));
    }

    @Test
    void rejeitaDatasInvalidasEOrdenacaoDesconhecida() throws Exception {
        for (String consulta : new String[]{"dataInicio=30-10-2026", "dataFim=2026-02-30",
                "dataInicio=2026-10-31&dataFim=2026-10-30", "sort=inexistente", "categoriaId=-1"}) {
            mvc.perform(get("/chamados?" + consulta).with(como(5L))).andExpect(status().isBadRequest());
        }
    }

    @Test
    void categoriasESetoresFiltramNomeSemDiferenciarMaiusculas() throws Exception {
        mvc.perform(get("/setores?nome=MANUTEN&page=0&size=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].sigla").value("MANUT"));
        mvc.perform(get("/categorias?nome=EQUIPAMENTOS&setorId=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/setores/1/categorias?size=1&page=1&sort=id"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].id").value(2))
                .andExpect(jsonPath("$.totalElementos").value(2));
    }

    @Test
    void usuariosCombinamNomeTipoESetor() throws Exception {
        mvc.perform(get("/usuarios?nome=CARLOS&tipo=TECNICO&setorId=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(3));
    }

    @Test
    void limitesEPadroesDePaginacao() throws Exception {
        mvc.perform(get("/setores")).andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroPagina").value(0)).andExpect(jsonPath("$.tamanhoPagina").value(10));
        mvc.perform(get("/usuarios?size=100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.tamanhoPagina").value(50));
        mvc.perform(get("/categorias?page=100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(0));
    }

    @Test
    void emailDuplicadoETecnicoSemSetorRetornam409() throws Exception {
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Outra Ana", "email":"ANA@ifrn.edu.br", "matricula":"456", "senha":"senha123", "tipo":"SOLICITANTE"}
                """))
                .andExpect(status().isConflict());
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Técnico", "email":"novo@ifrn.edu.br", "matricula":"456", "senha":"senha123", "tipo":"TECNICO"}
                """))
                .andExpect(status().isConflict());
    }

    @Test
    void exclusoesProtegemReferencias() throws Exception {
        abrir(1L, 1L, null);
        mvc.perform(delete("/categorias/1")).andExpect(status().isConflict());
        mvc.perform(delete("/setores/1")).andExpect(status().isConflict());
        mvc.perform(delete("/setores/2")).andExpect(status().isConflict());
        mvc.perform(delete("/categorias/4")).andExpect(status().isNoContent());
        mvc.perform(get("/categorias/4")).andExpect(status().isNotFound());
    }

    @Test
    void crudDeCadastros() throws Exception {
        mvc.perform(post("/setores").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Biblioteca\",\"sigla\":\"BIB\"}"))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"));
        Long id = jdbc.queryForObject("select id from setores where sigla='BIB'", Long.class);
        mvc.perform(get("/setores/{id}", id)).andExpect(status().isOk());
        mvc.perform(put("/setores/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Biblioteca Central\",\"sigla\":\"BIB\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/categorias").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Acervo\",\"setorId\":" + id + "}"))
                .andExpect(status().isCreated());
        Long categoriaId = jdbc.queryForObject("select id from categorias where nome='Acervo'", Long.class);
        mvc.perform(get("/categorias/{id}", categoriaId)).andExpect(status().isOk());
        mvc.perform(put("/categorias/{id}", categoriaId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Acervo Geral\",\"descricao\":\"Livros\",\"setorId\":" + id + "}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/categorias/{id}", categoriaId)).andExpect(status().isNoContent());
        mvc.perform(delete("/setores/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Eva", "email":"eva@ifrn.edu.br", "matricula":"999", "senha":"senha123", "tipo":"SOLICITANTE"}
                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.senha").doesNotExist());
        Long usuarioId = jdbc.queryForObject("select id from usuarios where email='eva@ifrn.edu.br'", Long.class);
        assertThat(jdbc.queryForObject("select senha from usuarios where id = ?", String.class, usuarioId))
                .startsWith("$2a$");
        mvc.perform(get("/usuarios/{id}", usuarioId)).andExpect(status().isOk());
        mvc.perform(put("/usuarios/{id}", usuarioId).contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Eva Santos", "email":"eva@ifrn.edu.br", "matricula":"999", "senha":"senha123", "tipo":"SOLICITANTE"}
                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Eva Santos"));
    }

    @Test
    void cancelamentoEPreservacaoDeFinalizados() throws Exception {
        Long id = abrir(1L, 2L, null);
        mvc.perform(patch("/chamados/{id}/cancelar", id).with(como(2L))).andExpect(status().isForbidden());
        mvc.perform(patch("/chamados/{id}/cancelar", id).with(como(1L)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(patch("/chamados/{id}/assumir", id).with(como(3L))).andExpect(status().isConflict());
        mvc.perform(patch("/chamados/{id}/cancelar", id).with(como(1L))).andExpect(status().isConflict());
    }

    @Test
    void solucaoEmBrancoViolaRegraDeNegocio() throws Exception {
        Long id = abrir(1L, 2L, null);
        servico.assumir(id, usuario(3L));
        mvc.perform(patch("/chamados/{id}/resolver", id).with(como(3L)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"solucao\":\"   \"}"))
                .andExpect(status().isConflict());
        assertThat(chamados.findById(id).orElseThrow().getStatus()).isEqualTo(StatusChamado.EM_ATENDIMENTO);
    }
}
