package br.edu.ifrn.chamados.auth.security;

import br.edu.ifrn.chamados.comum.exception.ErroResposta;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Escreve um {@link ErroResposta} em JSON direto na resposta. Usado pelos handlers de 401 e 403,
 * que rodam na cadeia de filtros, antes do {@code DispatcherServlet}, onde o
 * {@code TratadorGlobalException} não alcança.
 */
@Component
@RequiredArgsConstructor
public class RespostaErroJson {
    private final JsonMapper jsonMapper;

    public void escrever(HttpServletRequest requisicao, HttpServletResponse resposta, HttpStatus status,
            String mensagem) throws IOException {
        resposta.setStatus(status.value());
        resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        jsonMapper.writeValue(resposta.getOutputStream(),
                new ErroResposta(LocalDateTime.now(), status.value(), mensagem, requisicao.getRequestURI()));
    }
}
