package br.edu.ifrn.chamados.usuario.service;

import br.edu.ifrn.chamados.categoria.mapper.CategoriaMapperImpl;
import br.edu.ifrn.chamados.categoria.repository.CategoriaRepository;
import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.setor.mapper.SetorMapperImpl;
import br.edu.ifrn.chamados.setor.repository.SetorRepository;
import br.edu.ifrn.chamados.setor.service.SetorService;
import br.edu.ifrn.chamados.usuario.dto.UsuarioRequest;
import br.edu.ifrn.chamados.usuario.mapper.UsuarioMapperImpl;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {
    @Mock SetorRepository setores;
    @Mock CategoriaRepository categorias;
    @Mock UsuarioRepository usuarios;
    @Mock ChamadoRepository chamados;
    private UsuarioService usuarioService;

    @BeforeEach
    void preparar() {
        SetorService setorService = new SetorService(setores, categorias, usuarios, chamados,
                new SetorMapperImpl(), new CategoriaMapperImpl());
        usuarioService = new UsuarioService(usuarios, chamados, setorService, new UsuarioMapperImpl());
    }

    @Test
    void emailDuplicadoEhRejeitadoSemDiferenciarMaiusculas() {
        when(usuarios.existsByEmailIgnoreCaseAndIdNot("ana@ifrn.edu.br", 0L)).thenReturn(true);
        assertThatThrownBy(() -> usuarioService.criar(new UsuarioRequest("Ana", "ANA@ifrn.edu.br",
                "123", TipoUsuario.SOLICITANTE, null)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("Email");
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void tecnicoPrecisaDeSetor() {
        assertThatThrownBy(() -> usuarioService.criar(new UsuarioRequest("Carlos", "c@ifrn.edu.br",
                "123", TipoUsuario.TECNICO, null)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("setor");
    }

    @Test
    void mudarTipoDeUsuarioComChamadosEhRejeitado() {
        Usuario usuario = new Usuario();
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario));
        when(chamados.existsBySolicitanteIdOrTecnicoId(1L, 1L)).thenReturn(true);
        assertThatThrownBy(() -> usuarioService.atualizar(1L, new UsuarioRequest("Ana", "ana@ifrn.edu.br",
                "123", TipoUsuario.TECNICO, 1L))).isInstanceOf(RegraNegocioException.class);
    }
}
