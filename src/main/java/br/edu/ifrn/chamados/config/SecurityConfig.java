package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.auth.security.JwtAccessDeniedHandler;
import br.edu.ifrn.chamados.auth.security.JwtAuthenticationEntryPoint;
import br.edu.ifrn.chamados.auth.security.JwtAuthenticationFilter;
import br.edu.ifrn.chamados.auth.service.TokenService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * API stateless: sem sessão e sem cookie, cada requisição traz o JWT no cabeçalho {@code Authorization}.
 * Por isso o CSRF, que depende de o navegador mandar cookies sozinho, pode ser desabilitado.
 *
 * <p>Autorização em duas camadas: regras por URL aqui, no filtro, antes de chegar ao controller; e
 * {@code @PreAuthorize} nos métodos (habilitado por {@code @EnableMethodSecurity}), via proxy AOP.
 * {@code hasRole("X")} procura a authority {@code ROLE_X}, que vem de {@code Usuario.getAuthorities()}.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, TokenService tokenService,
            UserDetailsService userDetailsService, JwtAuthenticationEntryPoint entryPoint,
            JwtAccessDeniedHandler accessDeniedHandler) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Vale a primeira regra que bater: da mais específica para a mais genérica.
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/usuarios/me").authenticated()
                        .requestMatchers(HttpMethod.GET, "/setores/**", "/categorias/**").authenticated()
                        .requestMatchers("/setores/**", "/categorias/**", "/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/chamados").hasRole("SOLICITANTE")
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(tokenService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }

    /**
     * Provider do login. Por padrão o Spring confere {@code isEnabled()} antes da senha, então um usuário
     * desativado receberia "desativado" com qualquer senha, revelando que o email existe. Aqui a senha
     * é conferida primeiro e só depois o usuário ativo: quem errar a senha recebe sempre a mesma
     * {@code BadCredentialsException}. Email inexistente também vira {@code BadCredentialsException}.
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setPreAuthenticationChecks(usuario -> { });
        provider.setPostAuthenticationChecks(usuario -> {
            if (!usuario.isEnabled()) {
                throw new DisabledException("Usuário desativado");
            }
        });
        return provider;
    }

    /** Usado no login: delega ao provider acima (UserDetailsService + PasswordEncoder.matches). */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuracao) throws Exception {
        return configuracao.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
