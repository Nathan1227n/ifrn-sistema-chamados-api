package br.edu.ifrn.chamados.setor.service;

import br.edu.ifrn.chamados.categoria.mapper.CategoriaMapperImpl;
import br.edu.ifrn.chamados.categoria.repository.CategoriaRepository;
import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.setor.mapper.SetorMapperImpl;
import br.edu.ifrn.chamados.setor.model.Setor;
import br.edu.ifrn.chamados.setor.repository.SetorRepository;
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
class SetorServiceTest {
    @Mock SetorRepository setores;
    @Mock CategoriaRepository categorias;
    @Mock UsuarioRepository usuarios;
    @Mock ChamadoRepository chamados;
    private SetorService setorService;

    @BeforeEach
    void preparar() {
        setorService = new SetorService(setores, categorias, usuarios, chamados,
                new SetorMapperImpl(), new CategoriaMapperImpl());
    }

    @Test
    void setorComChamadosNaoPodeSerExcluido() {
        when(setores.findById(1L)).thenReturn(Optional.of(new Setor()));
        when(chamados.existsByCategoriaSetorId(1L)).thenReturn(true);
        assertThatThrownBy(() -> setorService.excluir(1L)).isInstanceOf(RegraNegocioException.class);
        verify(setores, never()).delete(any(Setor.class));
    }

    @Test
    void setorComCategoriasNaoPodeSerExcluido() {
        when(setores.findById(1L)).thenReturn(Optional.of(new Setor()));
        when(categorias.existsBySetorId(1L)).thenReturn(true);
        assertThatThrownBy(() -> setorService.excluir(1L)).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void setorComUsuariosNaoPodeSerExcluido() {
        when(setores.findById(1L)).thenReturn(Optional.of(new Setor()));
        when(usuarios.existsBySetorId(1L)).thenReturn(true);
        assertThatThrownBy(() -> setorService.excluir(1L)).isInstanceOf(RegraNegocioException.class);
    }
}
