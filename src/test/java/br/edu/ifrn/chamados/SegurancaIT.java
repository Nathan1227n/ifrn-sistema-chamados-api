package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.auth.security.JwtAuthenticationEntryPoint;
import br.edu.ifrn.chamados.auth.service.TokenService;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Critérios de aceite da segurança, com token real e usuário carregado do banco. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integracao")
class SegurancaIT {
    @Autowired MockMvc mvc;
    @Autowired TokenService tokenService;
    @Autowired UsuarioRepository usuarios;
    @Value("${jwt.secret}") String segredo;

    private Usuario admin() {
        return usuarios.findByEmailIgnoreCase("admin@ifrn.edu.br").orElseThrow();
    }

    private void esperar401(String autorizacao) throws Exception {
        var requisicao = get("/setores");
        if (autorizacao != null) {
            requisicao.header("Authorization", autorizacao);
        }
        mvc.perform(requisicao).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.timestamp").exists()).andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensagem").value(JwtAuthenticationEntryPoint.MENSAGEM))
                .andExpect(jsonPath("$.caminho").value("/setores"));
    }

    @Test
    void semTokenRetorna401() throws Exception {
        esperar401(null);
    }

    @Test
    void tokenInvalidoRetorna401() throws Exception {
        esperar401("Bearer abc");
    }

    @Test
    void tokenExpiradoRetorna401() throws Exception {
        String expirado = new TokenService(segredo, -1_000).gerarToken(admin());
        esperar401("Bearer " + expirado);
    }

    @Test
    void tokenValidoRetorna200() throws Exception {
        mvc.perform(get("/setores").header("Authorization", "Bearer " + tokenService.gerarToken(admin())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens").isArray());
    }

    @Test
    void loginContinuaAcessivelSemToken() throws Exception {
        mvc.perform(post("/auth/login")).andExpect(status().is(not(401)));
    }
}
