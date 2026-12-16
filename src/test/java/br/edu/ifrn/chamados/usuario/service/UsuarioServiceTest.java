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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {
    @Mock SetorRepository setores;
    @Mock CategoriaRepository categorias;
    @Mock UsuarioRepository usuarios;
    @Mock ChamadoRepository chamados;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private UsuarioService usuarioService;

    @BeforeEach
    void preparar() {
        SetorService setorService = new SetorService(setores, categorias, usuarios, chamados,
                new SetorMapperImpl(), new CategoriaMapperImpl());
        usuarioService = new UsuarioService(usuarios, chamados, setorService, new UsuarioMapperImpl(),
                passwordEncoder);
    }

    @Test
    void emailDuplicadoEhRejeitadoSemDiferenciarMaiusculas() {
        when(usuarios.existsByEmailIgnoreCaseAndIdNot("ana@ifrn.edu.br", 0L)).thenReturn(true);
        assertThatThrownBy(() -> usuarioService.criar(new UsuarioRequest("Ana", "ANA@ifrn.edu.br",
                "123", "senha123", TipoUsuario.SOLICITANTE, null)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("Email");
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void criarGravaSenhaComoHashBCrypt() {
        when(usuarios.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        usuarioService.criar(new UsuarioRequest("Ana", "ana@ifrn.edu.br", "123", "senha123",
                TipoUsuario.SOLICITANTE, null));
        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).saveAndFlush(salvo.capture());
        assertThat(salvo.getValue().getSenha()).startsWith("$2a$").isNotEqualTo("senha123");
        assertThat(passwordEncoder.matches("senha123", salvo.getValue().getSenha())).isTrue();
        assertThat(salvo.getValue().isAtivo()).isTrue();
    }

    @Test
    void tecnicoPrecisaDeSetor() {
        assertThatThrownBy(() -> usuarioService.criar(new UsuarioRequest("Carlos", "c@ifrn.edu.br",
                "123", "senha123", TipoUsuario.TECNICO, null)))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("setor");
    }

    @Test
    void mudarTipoDeUsuarioComChamadosEhRejeitado() {
        Usuario usuario = new Usuario();
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario));
        when(chamados.existsBySolicitanteIdOrTecnicoId(1L, 1L)).thenReturn(true);
        assertThatThrownBy(() -> usuarioService.atualizar(1L, new UsuarioRequest("Ana", "ana@ifrn.edu.br",
                "123", "senha123", TipoUsuario.TECNICO, 1L))).isInstanceOf(RegraNegocioException.class);
    }

    private Usuario existente(TipoUsuario tipo) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setTipo(tipo);
        usuario.setSenha("$2a$10$hashAtual");
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario));
        return usuario;
    }

    @Test
    void atualizarSemSenhaMantemAAtual() {
        Usuario usuario = existente(TipoUsuario.SOLICITANTE);
        when(usuarios.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        for (String senha : new String[]{null, ""}) {
            usuarioService.atualizar(1L, new UsuarioRequest("Ana", "ana@ifrn.edu.br", "123", senha,
                    TipoUsuario.SOLICITANTE, null));
            assertThat(usuario.getSenha()).isEqualTo("$2a$10$hashAtual");
        }
    }

    @Test
    void atualizarComSenhaGravaNovoHash() {
        Usuario usuario = existente(TipoUsuario.SOLICITANTE);
        when(usuarios.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        usuarioService.atualizar(1L, new UsuarioRequest("Ana", "ana@ifrn.edu.br", "123", "novaSenha1",
                TipoUsuario.SOLICITANTE, null));
        assertThat(passwordEncoder.matches("novaSenha1", usuario.getSenha())).isTrue();
    }

    @Test
    void desativarTecnicoMarcaInativo() {
        Usuario usuario = existente(TipoUsuario.TECNICO);
        when(usuarios.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        assertThat(usuarioService.desativar(1L).ativo()).isFalse();
        assertThat(usuario.isAtivo()).isFalse();
    }

    @Test
    void desativarQuemNaoEhTecnicoEhRejeitado() {
        for (TipoUsuario tipo : new TipoUsuario[]{TipoUsuario.ADMIN, TipoUsuario.SOLICITANTE}) {
            reset(usuarios);
            existente(tipo);
            assertThatThrownBy(() -> usuarioService.desativar(1L))
                    .isInstanceOf(RegraNegocioException.class).hasMessageContaining("técnicos");
        }
        verify(usuarios, never()).saveAndFlush(any());
    }
}
