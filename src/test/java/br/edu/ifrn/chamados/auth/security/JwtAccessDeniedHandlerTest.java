package br.edu.ifrn.chamados.auth.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;

class JwtAccessDeniedHandlerTest {
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final JwtAccessDeniedHandler handler = new JwtAccessDeniedHandler(new RespostaErroJson(jsonMapper));

    @Test
    void responde403ComErroRespostaEmJson() throws Exception {
        MockHttpServletRequest requisicao = new MockHttpServletRequest("DELETE", "/setores/1");
        MockHttpServletResponse resposta = new MockHttpServletResponse();

        handler.handle(requisicao, resposta, new AccessDeniedException("negado"));

        assertThat(resposta.getStatus()).isEqualTo(403);
        assertThat(resposta.getContentType()).startsWith("application/json");
        JsonNode corpo = jsonMapper.readTree(resposta.getContentAsString());
        assertThat(corpo.get("status").asInt()).isEqualTo(403);
        assertThat(corpo.get("mensagem").asString()).isEqualTo(JwtAccessDeniedHandler.MENSAGEM);
        assertThat(corpo.get("caminho").asString()).isEqualTo("/setores/1");
        assertThat(corpo.has("timestamp")).isTrue();
    }
}
