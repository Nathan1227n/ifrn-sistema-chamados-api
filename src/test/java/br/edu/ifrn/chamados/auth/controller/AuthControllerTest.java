package br.edu.ifrn.chamados.auth.controller;

import br.edu.ifrn.chamados.auth.dto.RegistrarRequest;
import br.edu.ifrn.chamados.auth.dto.TokenResponse;
import br.edu.ifrn.chamados.auth.security.JwtAccessDeniedHandler;
import br.edu.ifrn.chamados.auth.security.JwtAuthenticationEntryPoint;
import br.edu.ifrn.chamados.auth.security.RespostaErroJson;
import br.edu.ifrn.chamados.auth.service.AuthService;
import br.edu.ifrn.chamados.auth.service.TokenService;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.comum.exception.TratadorGlobalException;
import br.edu.ifrn.chamados.config.ConfiguracaoWeb;
import br.edu.ifrn.chamados.config.SecurityConfig;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.service.UsuarioDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Sem @WithMockUser: as duas rotas precisam funcionar sem token. */
@WebMvcTest(AuthController.class)
@Import({TratadorGlobalException.class, ConfiguracaoWeb.class, SecurityConfig.class, RespostaErroJson.class,
        JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class AuthControllerTest {
    private static final String LOGIN = "{\"email\":\"admin@ifrn.edu.br\",\"senha\":\"senha123\"}";
    @Autowired MockMvc mvc;
    @MockitoBean AuthService authService;
    @MockitoBean TokenService tokenService;
    @MockitoBean UsuarioDetailsService usuarioDetailsService;

    @Test
    void registrarSemTokenRetorna201ComLocationESemSenha() throws Exception {
        when(authService.registrar(any())).thenReturn(
                new UsuarioResponse(7L, "Ana", "ana@ifrn.edu.br", "2026", TipoUsuario.SOLICITANTE, null, null, true));
        mvc.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Ana","email":"ana@ifrn.edu.br","senha":"senha123","matricula":"2026"}"""))
                .andExpect(status().isCreated()).andExpect(header().string("Location", "/usuarios/7"))
                .andExpect(jsonPath("$.tipo").value("SOLICITANTE")).andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void campoTipoNoCorpoEhIgnorado() throws Exception {
        when(authService.registrar(any())).thenReturn(
                new UsuarioResponse(7L, "Ana", "ana@ifrn.edu.br", "2026", TipoUsuario.SOLICITANTE, null, null, true));
        mvc.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Ana","email":"ana@ifrn.edu.br","senha":"senha123","matricula":"2026","tipo":"ADMIN"}"""))
                .andExpect(status().isCreated());
        verify(authService).registrar(new RegistrarRequest("Ana", "ana@ifrn.edu.br", "senha123", "2026"));
    }

    @Test
    void registrarInvalidoRetorna400() throws Exception {
        mvc.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"","email":"nao-e-email","senha":"curta","matricula":""}"""))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(authService);
    }

    @Test
    void emailDuplicadoRetorna409() throws Exception {
        when(authService.registrar(any())).thenThrow(new RegraNegocioException("Email já cadastrado"));
        mvc.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Ana","email":"ana@ifrn.edu.br","senha":"senha123","matricula":"2026"}"""))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.mensagem").value("Email já cadastrado"));
    }

    @Test
    void loginSemTokenDevolveToken() throws Exception {
        when(authService.login(any())).thenReturn(new TokenResponse("jwt", "Bearer", 3600));
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").value("jwt"))
                .andExpect(jsonPath("$.tipo").value("Bearer")).andExpect(jsonPath("$.expiraEmSegundos").value(3600));
    }

    @Test
    void senhaErradaRetorna401ComMensagemGenerica() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("Bad credentials"));
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensagem").value("Email ou senha inválidos"))
                .andExpect(jsonPath("$.caminho").value("/auth/login")).andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void usuarioDesativadoRetorna403() throws Exception {
        when(authService.login(any())).thenThrow(new DisabledException("Usuário desativado"));
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.mensagem").value("Usuário desativado"));
    }

    @Test
    void loginInvalidoRetorna400() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"x\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authService);
    }
}
