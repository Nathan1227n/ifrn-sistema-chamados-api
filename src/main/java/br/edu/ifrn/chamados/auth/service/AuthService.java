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

    /** Sempre SOLICITANTE, sem setor; reaproveita as validações do {@link UsuarioService}. */
    public UsuarioResponse registrar(RegistrarRequest entrada) {
        return usuarioService.criar(new UsuarioRequest(entrada.nome(), entrada.email(), entrada.matricula(),
                entrada.senha(), TipoUsuario.SOLICITANTE, null));
    }

    public TokenResponse login(LoginRequest entrada) {
        Authentication autenticacao = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(entrada.email(), entrada.senha()));
        Usuario usuario = (Usuario) autenticacao.getPrincipal();
        return TokenResponse.bearer(tokenService.gerarToken(usuario), tokenService.getExpiracaoSegundos());
    }
}
