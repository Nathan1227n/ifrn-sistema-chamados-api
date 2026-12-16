package br.edu.ifrn.chamados.usuario.mapper;

import br.edu.ifrn.chamados.setor.model.Setor;
import br.edu.ifrn.chamados.usuario.dto.UsuarioRequest;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class UsuarioMapperTest {
    private final UsuarioMapper mapper = new UsuarioMapperImpl();

    @Test
    void toEntityNormalizaEmailEIgnoraSetorSenhaEAtivo() {
        Usuario usuario = mapper.toEntity(new UsuarioRequest(" Ana ", " Ana@IFRN.edu.br ", " 2026 ",
                "senha123", TipoUsuario.TECNICO, 1L));
        assertThat(usuario.getNome()).isEqualTo("Ana");
        assertThat(usuario.getEmail()).isEqualTo("ana@ifrn.edu.br");
        assertThat(usuario.getMatricula()).isEqualTo("2026");
        assertThat(usuario.getSetor()).isNull();
        assertThat(usuario.getSenha()).isNull();
        assertThat(usuario.isAtivo()).isTrue();
    }

    @Test
    void toResponseAchataSetorEAceitaUsuarioSemSetor() {
        Setor setor = new Setor();
        setor.setId(2L);
        setor.setNome("COTIC");
        Usuario tecnico = new Usuario();
        tecnico.setSetor(setor);
        UsuarioResponse resposta = mapper.toResponse(tecnico);
        assertThat(resposta.setorId()).isEqualTo(2L);
        assertThat(resposta.setorNome()).isEqualTo("COTIC");
        assertThat(mapper.toResponse(new Usuario()).setorId()).isNull();
    }

    @Test
    void toResponseNuncaExpoeASenha() {
        Usuario usuario = new Usuario();
        usuario.setNome("Ana");
        usuario.setEmail("ana@ifrn.edu.br");
        usuario.setSenha("$2a$10$hashQueNaoPodeVazar");
        UsuarioResponse resposta = mapper.toResponse(usuario);
        assertThat(Arrays.stream(UsuarioResponse.class.getRecordComponents()).map(RecordComponent::getName))
                .doesNotContain("senha", "password");
        assertThat(resposta.toString()).doesNotContain("hashQueNaoPodeVazar");
        assertThat(resposta.email()).isEqualTo("ana@ifrn.edu.br");
    }
}
