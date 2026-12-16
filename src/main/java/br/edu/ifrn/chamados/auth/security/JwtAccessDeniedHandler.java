package br.edu.ifrn.chamados.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** 403: o usuário está autenticado, mas não tem permissão para a rota. */
@Component
@RequiredArgsConstructor
public class JwtAccessDeniedHandler implements AccessDeniedHandler {
    public static final String MENSAGEM = "Acesso negado: você não tem permissão para este recurso";
    private final RespostaErroJson respostaErro;

    @Override
    public void handle(HttpServletRequest requisicao, HttpServletResponse resposta,
            AccessDeniedException erro) throws IOException {
        respostaErro.escrever(requisicao, resposta, HttpStatus.FORBIDDEN, MENSAGEM);
    }
}
