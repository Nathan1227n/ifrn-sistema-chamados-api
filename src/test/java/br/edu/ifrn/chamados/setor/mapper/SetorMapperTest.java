package br.edu.ifrn.chamados.setor.mapper;

import br.edu.ifrn.chamados.setor.dto.SetorRequest;
import br.edu.ifrn.chamados.setor.model.Setor;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class SetorMapperTest {
    private final SetorMapper mapper = new SetorMapperImpl();

    @Test
    void toEntityNormalizaTextoEIgnoraId() {
        Setor setor = mapper.toEntity(new SetorRequest("  Manutenção  ", " manut "));
        assertThat(setor.getId()).isNull();
        assertThat(setor.getNome()).isEqualTo("Manutenção");
        assertThat(setor.getSigla()).isEqualTo("MANUT");
    }

    @Test
    void atualizarAlteraAEntidadeExistenteSemTrocarOId() {
        Setor setor = new Setor();
        setor.setId(7L);
        setor.setNome("Antigo");
        setor.setSigla("ANT");
        mapper.atualizar(new SetorRequest("Novo", "nov"), setor);
        assertThat(setor.getId()).isEqualTo(7L);
        assertThat(setor.getNome()).isEqualTo("Novo");
        assertThat(setor.getSigla()).isEqualTo("NOV");
    }
}
