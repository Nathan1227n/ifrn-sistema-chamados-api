package br.edu.ifrn.chamados.auth.service;

import br.edu.ifrn.chamados.auth.dto.LoginRequest;
import br.edu.ifrn.chamados.auth.dto.RegistrarRequest;
import br.edu.ifrn.chamados.auth.dto.TokenResponse;
import br.edu.ifrn.chamados.usuario.dto.UsuarioRequest;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UsuarioService usuarioService;
    @Mock AuthenticationManager authenticationManager;
    @Mock TokenService tokenService;
    @InjectMocks AuthService authService;

    @Test
    void registrarSempreCriaSolicitanteSemSetor() {
        authService.registrar(new RegistrarRequest("Ana", "ana@ifrn.edu.br", "senha123", "2026"));

        ArgumentCaptor<UsuarioRequest> enviado = ArgumentCaptor.forClass(UsuarioRequest.class);
        verify(usuarioService).criar(enviado.capture());
        assertThat(enviado.getValue().tipo()).isEqualTo(TipoUsuario.SOLICITANTE);
        assertThat(enviado.getValue().setorId()).isNull();
        assertThat(enviado.getValue().email()).isEqualTo("ana@ifrn.edu.br");
        assertThat(enviado.getValue().senha()).isEqualTo("senha123");
    }

    @Test
    void loginValidoDevolveTokenBearer() {
        Usuario usuario = new Usuario();
        usuario.setEmail("admin@ifrn.edu.br");
        usuario.setTipo(TipoUsuario.ADMIN);
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
        when(tokenService.gerarToken(usuario)).thenReturn("jwt");
        when(tokenService.getExpiracaoSegundos()).thenReturn(3600L);

        TokenResponse resposta = authService.login(new LoginRequest("admin@ifrn.edu.br", "senha123"));

        assertThat(resposta).isEqualTo(new TokenResponse("jwt", "Bearer", 3600));
        verify(authenticationManager).authenticate(new UsernamePasswordAuthenticationToken("admin@ifrn.edu.br", "senha123"));
    }

    @Test
    void loginInvalidoPropagaBadCredentialsSemGerarToken() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("x"));
        assertThatThrownBy(() -> authService.login(new LoginRequest("admin@ifrn.edu.br", "errada")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokenService);
    }
}
