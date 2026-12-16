package br.edu.ifrn.chamados.auth.service;

import br.edu.ifrn.chamados.auth.exception.TokenInvalidoException;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import io.jsonwebtoken.security.WeakKeyException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class TokenServiceTest {
    private static final String CHAVE = "chave-de-teste-unitario-com-mais-de-32-bytes";
    private final TokenService tokenService = new TokenService(CHAVE, 3_600_000);

    private static Usuario tecnico() {
        Usuario usuario = new Usuario();
        usuario.setEmail("tecnico@ifrn.edu.br");
        usuario.setSenha("$2a$10$hash");
        usuario.setTipo(TipoUsuario.TECNICO);
        return usuario;
    }

    @Test
    void tokenValidoDevolveEmail() {
        String token = tokenService.gerarToken(tecnico());
        assertThat(tokenService.extrairEmail(token)).isEqualTo("tecnico@ifrn.edu.br");
    }

    @Test
    void payloadTemSubPerfilIatExpESemSenha() {
        String token = tokenService.gerarToken(tecnico());
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertThat(payload).contains("\"sub\":\"tecnico@ifrn.edu.br\"", "\"perfil\":\"TECNICO\"", "\"iat\":", "\"exp\":")
                .doesNotContain("senha", "$2a$");
    }

    @Test
    void headerUsaHs256MesmoComChaveLonga() {
        String token = new TokenService("chave-bem-mais-longa-que-48-bytes-que-faria-o-jjwt-escolher-hs384", 3_600_000)
                .gerarToken(tecnico());
        String header = new String(Base64.getUrlDecoder().decode(token.split("\\.")[0]), StandardCharsets.UTF_8);
        assertThat(header).contains("\"alg\":\"HS256\"");
    }

    @Test
    void tokenAlteradoLancaExcecao() {
        String[] partes = tokenService.gerarToken(tecnico()).split("\\.");
        String payloadFalso = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"sub\":\"admin@ifrn.edu.br\",\"perfil\":\"ADMIN\"}".getBytes(StandardCharsets.UTF_8));
        String adulterado = partes[0] + "." + payloadFalso + "." + partes[2];
        assertThatThrownBy(() -> tokenService.extrairEmail(adulterado)).isInstanceOf(TokenInvalidoException.class);
    }

    @Test
    void tokenAssinadoComOutraChaveLancaExcecao() {
        String token = new TokenService("outra-chave-qualquer-tambem-com-mais-de-32-bytes", 3_600_000)
                .gerarToken(tecnico());
        assertThatThrownBy(() -> tokenService.extrairEmail(token)).isInstanceOf(TokenInvalidoException.class);
    }

    @Test
    void tokenExpiradoLancaExcecao() {
        String token = new TokenService(CHAVE, -1_000).gerarToken(tecnico());
        assertThatThrownBy(() -> tokenService.extrairEmail(token)).isInstanceOf(TokenInvalidoException.class);
    }

    @Test
    void tokenMalformadoOuVazioLancaExcecao() {
        assertThatThrownBy(() -> tokenService.extrairEmail("nao-e-um-jwt")).isInstanceOf(TokenInvalidoException.class);
        assertThatThrownBy(() -> tokenService.extrairEmail("")).isInstanceOf(TokenInvalidoException.class);
    }

    @Test
    void chaveCurtaEhRecusada() {
        assertThatThrownBy(() -> new TokenService("curta", 3_600_000)).isInstanceOf(WeakKeyException.class);
    }
}
