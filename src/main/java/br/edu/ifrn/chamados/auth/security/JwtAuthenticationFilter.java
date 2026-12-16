package br.edu.ifrn.chamados.auth.security;

import br.edu.ifrn.chamados.auth.exception.TokenInvalidoException;
import br.edu.ifrn.chamados.auth.service.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lê {@code Authorization: Bearer <token>}, valida o token e, se ele for válido e o usuário estiver
 * ativo, coloca a autenticação no {@link SecurityContextHolder}. Sem token ou com token inválido,
 * apenas segue a cadeia: a regra {@code authenticated()} barra a requisição e o entry point responde 401.
 *
 * <p>Não é {@code @Component} de propósito: o Spring Boot registraria qualquer bean {@code Filter}
 * também como filtro de servlet, e ele rodaria duas vezes. A instância é criada na {@code SecurityConfig}.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String PREFIXO = "Bearer ";
    private final TokenService tokenService;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(TokenService tokenService, UserDetailsService userDetailsService) {
        this.tokenService = tokenService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        String cabecalho = requisicao.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecalho != null && cabecalho.startsWith(PREFIXO)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            autenticar(cabecalho.substring(PREFIXO.length()).trim(), requisicao);
        }
        cadeia.doFilter(requisicao, resposta);
    }

    private void autenticar(String token, HttpServletRequest requisicao) {
        try {
            UserDetails usuario = userDetailsService.loadUserByUsername(tokenService.extrairEmail(token));
            if (!usuario.isEnabled()) {
                return;
            }
            var autenticacao = new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
            autenticacao.setDetails(new WebAuthenticationDetailsSource().buildDetails(requisicao));
            SecurityContextHolder.getContext().setAuthentication(autenticacao);
        } catch (TokenInvalidoException | UsernameNotFoundException e) {
            // Não autentica; o entry point responde 401 se a rota exigir login.
        }
    }
}
