package br.edu.ifrn.chamados.categoria.service;

import br.edu.ifrn.chamados.categoria.dto.CategoriaRequest;
import br.edu.ifrn.chamados.categoria.mapper.CategoriaMapperImpl;
import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.categoria.repository.CategoriaRepository;
import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.setor.mapper.SetorMapperImpl;
import br.edu.ifrn.chamados.setor.model.Setor;
import br.edu.ifrn.chamados.setor.repository.SetorRepository;
import br.edu.ifrn.chamados.setor.service.SetorService;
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
class CategoriaServiceTest {
    @Mock SetorRepository setores;
    @Mock CategoriaRepository categorias;
    @Mock UsuarioRepository usuarios;
    @Mock ChamadoRepository chamados;
    private CategoriaService categoriaService;

    @BeforeEach
    void preparar() {
        SetorService setorService = new SetorService(setores, categorias, usuarios, chamados,
                new SetorMapperImpl(), new CategoriaMapperImpl());
        categoriaService = new CategoriaService(categorias, chamados, setorService, new CategoriaMapperImpl());
    }

    @Test
    void categoriaComChamadosNaoPodeSerExcluida() {
        when(categorias.findById(1L)).thenReturn(Optional.of(new Categoria()));
        when(chamados.existsByCategoriaId(1L)).thenReturn(true);
        assertThatThrownBy(() -> categoriaService.excluir(1L)).isInstanceOf(RegraNegocioException.class);
        verify(categorias, never()).delete(any(Categoria.class));
    }

    @Test
    void mudarSetorDeCategoriaComChamadosEhRejeitado() {
        Setor setor = new Setor();
        setor.setId(1L);
        Categoria categoria = new Categoria();
        categoria.setSetor(setor);
        when(categorias.findById(1L)).thenReturn(Optional.of(categoria));
        when(chamados.existsByCategoriaId(1L)).thenReturn(true);
        assertThatThrownBy(() -> categoriaService.atualizar(1L, new CategoriaRequest("Redes", null, 2L)))
                .isInstanceOf(RegraNegocioException.class);
    }
}
