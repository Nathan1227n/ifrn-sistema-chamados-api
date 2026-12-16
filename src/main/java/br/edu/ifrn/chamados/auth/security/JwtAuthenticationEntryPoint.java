package br.edu.ifrn.chamados.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/** 401: a rota exige autenticação e a requisição não trouxe um token válido. */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {
    public static final String MENSAGEM = "Não autenticado: token ausente, inválido ou expirado";
    private final RespostaErroJson respostaErro;

    @Override
    public void commence(HttpServletRequest requisicao, HttpServletResponse resposta,
            AuthenticationException erro) throws IOException {
        respostaErro.escrever(requisicao, resposta, HttpStatus.UNAUTHORIZED, MENSAGEM);
    }
}
