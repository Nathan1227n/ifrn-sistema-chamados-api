package br.edu.ifrn.chamados.auth.security;

import br.edu.ifrn.chamados.auth.exception.TokenInvalidoException;
import br.edu.ifrn.chamados.auth.service.TokenService;
import br.edu.ifrn.chamados.chamado.controller.ChamadoController;
import br.edu.ifrn.chamados.chamado.service.ChamadoService;
import br.edu.ifrn.chamados.comum.exception.TratadorGlobalException;
import br.edu.ifrn.chamados.config.ConfiguracaoWeb;
import br.edu.ifrn.chamados.config.SecurityConfig;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.service.UsuarioDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChamadoController.class)
@Import({TratadorGlobalException.class, ConfiguracaoWeb.class, SecurityConfig.class, RespostaErroJson.class,
        JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class SegurancaControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ChamadoService servico;
    @MockitoBean TokenService tokenService;
    @MockitoBean UsuarioDetailsService usuarioDetailsService;

    private static Usuario usuario(boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setEmail("ana@ifrn.edu.br");
        usuario.setSenha("$2a$10$hash");
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        usuario.setAtivo(ativo);
        return usuario;
    }

    private static void esperar401(ResultActions resultado, String caminho) throws Exception {
        resultado.andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.timestamp").exists()).andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensagem").value(JwtAuthenticationEntryPoint.MENSAGEM))
                .andExpect(jsonPath("$.caminho").value(caminho));
    }

    @Test
    void semTokenRetorna401EmJson() throws Exception {
        esperar401(mvc.perform(get("/chamados")), "/chamados");
        verifyNoInteractions(servico);
    }

    @Test
    void tokenInvalidoRetorna401EmJson() throws Exception {
        when(tokenService.extrairEmail("abc")).thenThrow(new TokenInvalidoException("inválido", null));
        esperar401(mvc.perform(get("/chamados").header("Authorization", "Bearer abc")), "/chamados");
        verifyNoInteractions(servico);
    }

    @Test
    void cabecalhoSemBearerRetorna401() throws Exception {
        esperar401(mvc.perform(get("/chamados").header("Authorization", "Basic YWJjOmRlZg==")), "/chamados");
        verifyNoInteractions(tokenService);
    }

    @Test
    void tokenValidoAutentica() throws Exception {
        when(tokenService.extrairEmail("valido")).thenReturn("ana@ifrn.edu.br");
        when(usuarioDetailsService.loadUserByUsername("ana@ifrn.edu.br")).thenReturn(usuario(true));
        mvc.perform(get("/chamados").header("Authorization", "Bearer valido")).andExpect(status().isOk());
    }

    @Test
    void tokenValidoDeUsuarioDesativadoRetorna401() throws Exception {
        when(tokenService.extrairEmail("valido")).thenReturn("ana@ifrn.edu.br");
        when(usuarioDetailsService.loadUserByUsername("ana@ifrn.edu.br")).thenReturn(usuario(false));
        esperar401(mvc.perform(get("/chamados").header("Authorization", "Bearer valido")), "/chamados");
    }

    @Test
    @WithMockUser
    void accessDeniedDoServiceRetorna403EmJsonEnaoQuinhentos() throws Exception {
        when(servico.buscar(eq(1L), any())).thenThrow(new AccessDeniedException("negado"));
        mvc.perform(get("/chamados/1")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403)).andExpect(jsonPath("$.caminho").value("/chamados/1"));
    }

    @Test
    void rotasAuthNaoExigemToken() throws Exception {
        // O AuthController não é carregado neste teste: 404 (e não 401) mostra que /auth/** é público.
        mvc.perform(post("/auth/login")).andExpect(status().isNotFound());
        verifyNoInteractions(tokenService, usuarioDetailsService);
    }
}
