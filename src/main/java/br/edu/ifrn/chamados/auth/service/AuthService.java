package br.edu.ifrn.chamados.auth.service;

import br.edu.ifrn.chamados.auth.dto.LoginRequest;
import br.edu.ifrn.chamados.auth.dto.RegistrarRequest;
import br.edu.ifrn.chamados.auth.dto.TokenResponse;
import br.edu.ifrn.chamados.usuario.dto.UsuarioRequest;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UsuarioService usuarioService;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    /**
     * Força {@code SOLICITANTE} e sem setor, e reaproveita o cadastro do {@link UsuarioService}:
     * mesma checagem de email duplicado (409), normalização dos campos e senha em BCrypt.
     */
    public UsuarioResponse registrar(RegistrarRequest entrada) {
        return usuarioService.criar(new UsuarioRequest(entrada.nome(), entrada.email(), entrada.matricula(),
                entrada.senha(), TipoUsuario.SOLICITANTE, null));
    }

    /**
     * O {@link AuthenticationManager} carrega o usuário pelo {@code UserDetailsService}, compara a senha
     * com {@code PasswordEncoder.matches} e confere {@code isEnabled()}. Falhas viram
     * {@code BadCredentialsException} (401) ou {@code DisabledException} (403) no tratador global.
     */
    public TokenResponse login(LoginRequest entrada) {
        Authentication autenticacao = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(entrada.email(), entrada.senha()));
        Usuario usuario = (Usuario) autenticacao.getPrincipal();
        return TokenResponse.bearer(tokenService.gerarToken(usuario), tokenService.getExpiracaoSegundos());
    }
}
