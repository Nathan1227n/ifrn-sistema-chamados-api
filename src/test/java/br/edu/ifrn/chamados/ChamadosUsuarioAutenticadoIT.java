package br.edu.ifrn.chamados;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Critérios de aceite da #16 com tokens reais: quem executa é o usuário do token, nunca um id do corpo.
 * Seed: Ana e Bruno solicitantes, Carlos técnico da COTIC (setor 1), Daniela técnica da Manutenção (setor 2).
 * Categorias 1 e 2 são da COTIC; 3 e 4, da Manutenção.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integracao")
@Transactional
class ChamadosUsuarioAutenticadoIT {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper jsonMapper;

    private String token(String email) throws Exception {
        String corpo = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"senha123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + jsonMapper.readTree(corpo).get("token").asString();
    }

    private JsonNode json(String corpo) {
        return jsonMapper.readTree(corpo);
    }

    /** Abre um chamado e tenta se passar por outro solicitante no corpo: o campo é ignorado. */
    private long abrir(String token, long categoriaId) throws Exception {
        String corpo = mvc.perform(post("/chamados").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Projetor","descricao":"Não liga","local":"Sala 1","categoriaId":%d,"solicitanteId":2}"""
                                .formatted(categoriaId)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json(corpo).get("id").asLong();
    }

    @Test
    void solicitanteDoCorpoEhIgnoradoEODonoEhOUsuarioDoToken() throws Exception {
        String ana = token("ana@ifrn.edu.br");
        long id = abrir(ana, 1);
        mvc.perform(get("/chamados/{id}", id).header("Authorization", ana))
                .andExpect(status().isOk()).andExpect(jsonPath("$.chamado.solicitanteId").value(1));
    }

    @Test
    void solicitanteBNaoVeChamadoDoSolicitanteA() throws Exception {
        long id = abrir(token("ana@ifrn.edu.br"), 1);
        mvc.perform(get("/chamados/{id}", id).header("Authorization", token("bruno@ifrn.edu.br")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.caminho").value("/chamados/" + id));
    }

    @Test
    void solicitanteSoListaOsPropriosMesmoPedindoOsDeOutro() throws Exception {
        String ana = token("ana@ifrn.edu.br");
        abrir(ana, 1);
        abrir(token("bruno@ifrn.edu.br"), 3);
        String corpo = mvc.perform(get("/chamados?solicitanteId=2&size=50").header("Authorization", ana))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode itens = json(corpo).get("itens");
        assertThat(itens.size()).isPositive();
        itens.forEach(item -> assertThat(item.get("solicitanteId").asLong()).isEqualTo(1L));
    }

    @Test
    void tecnicoDaCoticSoVeChamadosDaCotic() throws Exception {
        String ana = token("ana@ifrn.edu.br");
        abrir(ana, 1);
        long daManutencao = abrir(ana, 3);
        String carlos = token("carlos@ifrn.edu.br");
        String corpo = mvc.perform(get("/chamados?setorId=2&size=50").header("Authorization", carlos))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode itens = json(corpo).get("itens");
        assertThat(itens.size()).isPositive();
        itens.forEach(item -> assertThat(item.get("setorId").asLong()).isEqualTo(1L));
        mvc.perform(get("/chamados/{id}", daManutencao).header("Authorization", carlos)).andExpect(status().isForbidden());
    }

    @Test
    void tecnicaDaManutencaoNaoAssumeChamadoDaCotic() throws Exception {
        long id = abrir(token("ana@ifrn.edu.br"), 1);
        mvc.perform(patch("/chamados/{id}/assumir", id).header("Authorization", token("daniela@ifrn.edu.br")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.mensagem").value("Técnico não pertence ao setor responsável"));
    }

    @Test
    void fluxoCompletoUsaSempreOUsuarioDoToken() throws Exception {
        String ana = token("ana@ifrn.edu.br");
        String carlos = token("carlos@ifrn.edu.br");
        long id = abrir(ana, 2);

        mvc.perform(patch("/chamados/{id}/assumir", id).header("Authorization", carlos))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tecnicoId").value(3));
        mvc.perform(post("/chamados/{id}/interacoes", id).header("Authorization", ana).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"Ainda não liga\",\"autorId\":3}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.autorId").value(1));
        // Bruno não participa do chamado.
        mvc.perform(post("/chamados/{id}/interacoes", id).header("Authorization", token("bruno@ifrn.edu.br"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Oi\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/chamados/{id}/resolver", id).header("Authorization", carlos).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solucao\":\"Fonte substituída\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVIDO"));
    }

    @Test
    void soODonoCancela() throws Exception {
        long id = abrir(token("ana@ifrn.edu.br"), 1);
        mvc.perform(patch("/chamados/{id}/cancelar", id).header("Authorization", token("bruno@ifrn.edu.br")))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/chamados/{id}/cancelar", id).header("Authorization", token("ana@ifrn.edu.br")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADO"));
    }
}
