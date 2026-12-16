package br.edu.ifrn.chamados.auth.security;

import br.edu.ifrn.chamados.auth.service.TokenService;
import br.edu.ifrn.chamados.chamado.controller.ChamadoController;
import br.edu.ifrn.chamados.chamado.service.ChamadoService;
import br.edu.ifrn.chamados.comum.exception.TratadorGlobalException;
import br.edu.ifrn.chamados.config.ConfiguracaoWeb;
import br.edu.ifrn.chamados.config.SecurityConfig;
import br.edu.ifrn.chamados.setor.controller.SetorController;
import br.edu.ifrn.chamados.setor.service.SetorService;
import br.edu.ifrn.chamados.usuario.controller.UsuarioController;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.service.UsuarioDetailsService;
import br.edu.ifrn.chamados.usuario.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tabela de permissões: regras por URL (SecurityConfig) e @PreAuthorize (ChamadoController). */
@WebMvcTest({ChamadoController.class, SetorController.class, UsuarioController.class})
@Import({TratadorGlobalException.class, ConfiguracaoWeb.class, SecurityConfig.class, RespostaErroJson.class,
        JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class AutorizacaoControllerTest {
    private static final String SETOR = "{\"nome\":\"Biblioteca\",\"sigla\":\"BIB\"}";
    private static final String CHAMADO = """
            {"titulo":"Projetor","descricao":"Não liga","local":"Sala 1","prioridade":"ALTA","categoriaId":1,"solicitanteId":1}""";
    private static final String TECNICO = """
            {"nome":"Novo Técnico","email":"tec@ifrn.edu.br","matricula":"T1","senha":"senha123","tipo":"TECNICO","setorId":1}""";

    @Autowired MockMvc mvc;
    @MockitoBean ChamadoService chamados;
    @MockitoBean SetorService setores;
    @MockitoBean UsuarioService usuarios;
    @MockitoBean TokenService tokenService;
    @MockitoBean UsuarioDetailsService usuarioDetailsService;

    private static void esperar403(ResultActions resultado) throws Exception {
        resultado.andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensagem").value(JwtAccessDeniedHandler.MENSAGEM))
                .andExpect(jsonPath("$.timestamp").exists()).andExpect(jsonPath("$.caminho").exists());
    }

    // --- regras por URL ---

    @Test
    @WithMockUser(roles = "SOLICITANTE")
    void solicitanteNaoCriaSetor() throws Exception {
        esperar403(mvc.perform(post("/setores").contentType(MediaType.APPLICATION_JSON).content(SETOR)));
        verifyNoInteractions(setores);
    }

    @Test
    @WithMockUser(roles = "TECNICO")
    void tecnicoNaoEditaNemExcluiSetor() throws Exception {
        esperar403(mvc.perform(put("/setores/1").contentType(MediaType.APPLICATION_JSON).content(SETOR)));
        esperar403(mvc.perform(delete("/setores/1")));
        verifyNoInteractions(setores);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCriaSetor() throws Exception {
        mvc.perform(post("/setores").contentType(MediaType.APPLICATION_JSON).content(SETOR))
                .andExpect(status().is(not403()));
        verify(setores).criar(any());
    }

    @Test
    @WithMockUser(roles = {"SOLICITANTE"})
    void todosOsAutenticadosLeemSetores() throws Exception {
        mvc.perform(get("/setores")).andExpect(status().isOk());
        mvc.perform(get("/setores/1")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "TECNICO")
    void tecnicoNaoAbreChamado() throws Exception {
        esperar403(mvc.perform(post("/chamados").contentType(MediaType.APPLICATION_JSON).content(CHAMADO)));
        verifyNoInteractions(chamados);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminNaoAbreChamado() throws Exception {
        esperar403(mvc.perform(post("/chamados").contentType(MediaType.APPLICATION_JSON).content(CHAMADO)));
    }

    @Test
    @WithMockUser(roles = "SOLICITANTE")
    void solicitanteAbreChamado() throws Exception {
        mvc.perform(post("/chamados").contentType(MediaType.APPLICATION_JSON).content(CHAMADO))
                .andExpect(status().is(not403()));
        verify(chamados).abrir(any());
    }

    @Test
    @WithMockUser(roles = {"SOLICITANTE", "TECNICO"})
    void soAdminGerenciaUsuarios() throws Exception {
        esperar403(mvc.perform(get("/usuarios")));
        esperar403(mvc.perform(get("/usuarios/1")));
        esperar403(mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(TECNICO)));
        esperar403(mvc.perform(put("/usuarios/1").contentType(MediaType.APPLICATION_JSON).content(TECNICO)));
        esperar403(mvc.perform(patch("/usuarios/3/desativar")));
        verifyNoInteractions(usuarios);
    }

    // --- @PreAuthorize no ChamadoController ---

    @Test
    @WithMockUser(roles = {"ADMIN", "SOLICITANTE"})
    void soTecnicoAssumeEResolve() throws Exception {
        esperar403(mvc.perform(patch("/chamados/1/assumir").contentType(MediaType.APPLICATION_JSON).content("{\"tecnicoId\":3}")));
        esperar403(mvc.perform(patch("/chamados/1/resolver").contentType(MediaType.APPLICATION_JSON)
                .content("{\"tecnicoId\":3,\"solucao\":\"Trocado\"}")));
        verifyNoInteractions(chamados);
    }

    @Test
    @WithMockUser(roles = "TECNICO")
    void tecnicoAssume() throws Exception {
        mvc.perform(patch("/chamados/1/assumir").contentType(MediaType.APPLICATION_JSON).content("{\"tecnicoId\":3}"))
                .andExpect(status().isOk());
        verify(chamados).assumir(eq(1L), any());
    }

    @Test
    @WithMockUser(roles = {"ADMIN", "TECNICO"})
    void soSolicitanteCancela() throws Exception {
        esperar403(mvc.perform(patch("/chamados/1/cancelar").contentType(MediaType.APPLICATION_JSON).content("{\"solicitanteId\":1}")));
        verifyNoInteractions(chamados);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminNaoInterage() throws Exception {
        esperar403(mvc.perform(post("/chamados/1/interacoes").contentType(MediaType.APPLICATION_JSON)
                .content("{\"autorId\":5,\"texto\":\"Oi\"}")));
        verifyNoInteractions(chamados);
    }

    // --- gestão de técnicos pelo ADMIN ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCadastraTecnicoComSetor() throws Exception {
        when(usuarios.criar(any())).thenReturn(new UsuarioResponse(9L, "Novo Técnico", "tec@ifrn.edu.br", "T1",
                TipoUsuario.TECNICO, 1L, "COTIC", true));
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(TECNICO))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("TECNICO"))
                .andExpect(jsonPath("$.setorId").value(1)).andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void cadastroSemSenhaRetorna400MasEdicaoSemSenhaPassa() throws Exception {
        String semSenha = TECNICO.replace("\"senha\":\"senha123\",", "");
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(semSenha))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensagem").value("senha: valor inválido"));
        mvc.perform(put("/usuarios/9").contentType(MediaType.APPLICATION_JSON).content(semSenha))
                .andExpect(status().isOk());
        mvc.perform(put("/usuarios/9").contentType(MediaType.APPLICATION_JSON).content(TECNICO.replace("senha123", "curta")))
                .andExpect(status().isBadRequest());
        verify(usuarios, never()).criar(any());
        verify(usuarios).atualizar(eq(9L), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminDesativaTecnico() throws Exception {
        when(usuarios.desativar(3L)).thenReturn(new UsuarioResponse(3L, "Carlos", "carlos@ifrn.edu.br", "1",
                TipoUsuario.TECNICO, 1L, "COTIC", false));
        mvc.perform(patch("/usuarios/3/desativar")).andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void qualquerAutenticadoVeOsProprioDados() throws Exception {
        Usuario logado = new Usuario();
        logado.setId(4L);
        logado.setEmail("tec@ifrn.edu.br");
        logado.setTipo(TipoUsuario.TECNICO);
        when(usuarios.buscar(4L)).thenReturn(new UsuarioResponse(4L, "Daniela", "tec@ifrn.edu.br", "1",
                TipoUsuario.TECNICO, 2L, "MANUT", true));
        mvc.perform(get("/usuarios/me").with(user(logado))).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4)).andExpect(jsonPath("$.email").value("tec@ifrn.edu.br"));
    }

    private static org.hamcrest.Matcher<Integer> not403() {
        return org.hamcrest.Matchers.not(403);
    }
}
