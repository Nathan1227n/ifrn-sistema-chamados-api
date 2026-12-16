package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.auth.service.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Cadastro e login com o banco real e os usuários do seed (senha senha123). Sem token em nenhuma chamada. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integracao")
@Transactional
class AuthIT {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper jsonMapper;
    @Autowired TokenService tokenService;

    private String login(String email, String senha) {
        return "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";
    }

    @Test
    void registrarComTipoAdminCriaSolicitanteComSenhaBCrypt() throws Exception {
        mvc.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Novo Aluno","email":"Novo.Aluno@IFRN.edu.br","senha":"senhaforte","matricula":"2026999","tipo":"ADMIN","setorId":1}"""))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("SOLICITANTE"))
                .andExpect(jsonPath("$.setorId").isEmpty()).andExpect(jsonPath("$.senha").doesNotExist());

        var linha = jdbc.queryForMap("select tipo, setor_id, senha, ativo from usuarios where email = 'novo.aluno@ifrn.edu.br'");
        assertThat(linha.get("tipo")).isEqualTo("SOLICITANTE");
        assertThat(linha.get("setor_id")).isNull();
        assertThat((String) linha.get("senha")).startsWith("$2a$").isNotEqualTo("senhaforte");
        assertThat(linha.get("ativo")).isEqualTo(true);

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(login("novo.aluno@ifrn.edu.br", "senhaforte"))).andExpect(status().isOk());
    }

    @Test
    void registrarEmailDuplicadoRetorna409() throws Exception {
        mvc.perform(post("/auth/registrar").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Outra Ana","email":"ANA@ifrn.edu.br","senha":"senha123","matricula":"1"}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void loginDoAdminDoSeedDevolveTokenQueAbreRotaProtegida() throws Exception {
        String corpo = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("admin@ifrn.edu.br", "senha123")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEmSegundos").value(tokenService.getExpiracaoSegundos()))
                .andReturn().getResponse().getContentAsString();
        String token = jsonMapper.readTree(corpo).get("token").asString();

        assertThat(tokenService.extrairEmail(token)).isEqualTo("admin@ifrn.edu.br");
        mvc.perform(get("/setores").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void senhaErradaEEmailInexistenteRetornamOMesmo401() throws Exception {
        for (String corpo : new String[]{login("admin@ifrn.edu.br", "errada123"), login("ninguem@ifrn.edu.br", "senha123")}) {
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.mensagem").value("Email ou senha inválidos"))
                    .andExpect(jsonPath("$.caminho").value("/auth/login"));
        }
    }

    @Test
    void tecnicoDesativadoNaoConsegueEntrar() throws Exception {
        jdbc.update("update usuarios set ativo = false where email = 'carlos@ifrn.edu.br'");

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("carlos@ifrn.edu.br", "senha123")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.mensagem").value("Usuário desativado"));
        // Com a senha errada, a resposta é igual à de qualquer outra conta: não revela que o email existe.
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("carlos@ifrn.edu.br", "errada123")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.mensagem").value("Email ou senha inválidos"));
    }
}
