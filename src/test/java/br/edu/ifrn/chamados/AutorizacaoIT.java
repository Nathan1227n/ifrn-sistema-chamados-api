package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.auth.security.JwtAccessDeniedHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Critérios de aceite da autorização com tokens reais, obtidos pelo login dos usuários do seed. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integracao")
@Transactional
class AutorizacaoIT {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper jsonMapper;

    private String token(String email, String senha) throws Exception {
        String corpo = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + jsonMapper.readTree(corpo).get("token").asString();
    }

    private static void esperar403(ResultActions resultado, String caminho) throws Exception {
        resultado.andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensagem").value(JwtAccessDeniedHandler.MENSAGEM))
                .andExpect(jsonPath("$.caminho").value(caminho)).andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void solicitanteNaoCriaSetor() throws Exception {
        esperar403(mvc.perform(post("/setores").header("Authorization", token("ana@ifrn.edu.br", "senha123"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Biblioteca\",\"sigla\":\"BIB\"}")), "/setores");
    }

    @Test
    void tecnicoNaoAbreChamado() throws Exception {
        esperar403(mvc.perform(post("/chamados").header("Authorization", token("carlos@ifrn.edu.br", "senha123"))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"titulo":"Projetor","descricao":"Não liga","local":"Sala 1","prioridade":"ALTA","categoriaId":1,"solicitanteId":3}""")),
                "/chamados");
    }

    @Test
    void preAuthorizeBarraAdminDeAssumirChamado() throws Exception {
        esperar403(mvc.perform(patch("/chamados/1/assumir").header("Authorization", token("admin@ifrn.edu.br", "senha123"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"tecnicoId\":3}")), "/chamados/1/assumir");
    }

    @Test
    void todosLeemCategoriasMasSoAdminListaUsuarios() throws Exception {
        String solicitante = token("ana@ifrn.edu.br", "senha123");
        mvc.perform(get("/categorias").header("Authorization", solicitante)).andExpect(status().isOk());
        esperar403(mvc.perform(get("/usuarios").header("Authorization", solicitante)), "/usuarios");
        mvc.perform(get("/usuarios").header("Authorization", token("admin@ifrn.edu.br", "senha123")))
                .andExpect(status().isOk());
    }

    @Test
    void meDevolveOUsuarioLogado() throws Exception {
        mvc.perform(get("/usuarios/me").header("Authorization", token("ana@ifrn.edu.br", "senha123")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("ana@ifrn.edu.br"))
                .andExpect(jsonPath("$.tipo").value("SOLICITANTE")).andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void adminCadastraEditaEDesativaTecnico() throws Exception {
        String admin = token("admin@ifrn.edu.br", "senha123");
        String corpo = mvc.perform(post("/usuarios").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Técnico Novo","email":"tecnico.novo@ifrn.edu.br","matricula":"T100","senha":"senhaTec1","tipo":"TECNICO","setorId":1}"""))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("TECNICO"))
                .andExpect(jsonPath("$.setorId").value(1)).andExpect(jsonPath("$.ativo").value(true))
                .andReturn().getResponse().getContentAsString();
        long id = jsonMapper.readTree(corpo).get("id").asLong();

        // PUT sem senha mantém a atual.
        mvc.perform(put("/usuarios/{id}", id).header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Técnico Renomeado","email":"tecnico.novo@ifrn.edu.br","matricula":"T100","tipo":"TECNICO","setorId":1}"""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Técnico Renomeado"));
        String tokenDoTecnico = token("tecnico.novo@ifrn.edu.br", "senhaTec1");
        mvc.perform(get("/usuarios/me").header("Authorization", tokenDoTecnico)).andExpect(status().isOk());

        mvc.perform(patch("/usuarios/{id}/desativar", id).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));

        // Desativado: não loga, e o token que ele já tinha deixa de valer.
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"tecnico.novo@ifrn.edu.br\",\"senha\":\"senhaTec1\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.mensagem").value("Usuário desativado"));
        mvc.perform(get("/usuarios/me").header("Authorization", tokenDoTecnico)).andExpect(status().isUnauthorized());
    }

    @Test
    void soTecnicosPodemSerDesativados() throws Exception {
        mvc.perform(patch("/usuarios/1/desativar").header("Authorization", token("admin@ifrn.edu.br", "senha123")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.mensagem").value("Apenas técnicos podem ser desativados"));
    }
}
