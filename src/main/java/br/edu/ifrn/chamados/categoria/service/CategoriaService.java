package br.edu.ifrn.chamados.categoria.service;

import br.edu.ifrn.chamados.categoria.dto.CategoriaRequest;
import br.edu.ifrn.chamados.categoria.dto.CategoriaResponse;
import br.edu.ifrn.chamados.categoria.mapper.CategoriaMapper;
import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.categoria.repository.CategoriaRepository;
import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.comum.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.comum.paginacao.PaginaResposta;
import br.edu.ifrn.chamados.comum.paginacao.Paginacao;
import br.edu.ifrn.chamados.comum.specification.Filtros;
import br.edu.ifrn.chamados.setor.model.Setor;
import br.edu.ifrn.chamados.setor.service.SetorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {
    private final CategoriaRepository categorias;
    private final ChamadoRepository chamados;
    private final SetorService setores;
    private final CategoriaMapper mapper;

    public Categoria obter(Long id) {
        return categorias.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada"));
    }

    public CategoriaResponse buscar(Long id) {
        return mapper.toResponse(obter(id));
    }

    public PaginaResposta<CategoriaResponse> listar(String nome, Long setorId, Pageable pagina) {
        return PaginaResposta.de(categorias.findAll(Filtros.<Categoria>nomeContem(nome)
                .and(Filtros.igual("setor.id", setorId)),
                Paginacao.validar(pagina, "id", "nome", "descricao", "setor.id")).map(mapper::toResponse));
    }

    @Transactional
    public CategoriaResponse criar(CategoriaRequest entrada) {
        Setor setor = setores.obter(entrada.setorId());
        Categoria categoria = mapper.toEntity(entrada);
        categoria.setSetor(setor);
        return mapper.toResponse(categorias.saveAndFlush(categoria));
    }

    @Transactional
    public CategoriaResponse atualizar(Long id, CategoriaRequest entrada) {
        Categoria categoria = obter(id);
        if (!categoria.getSetor().getId().equals(entrada.setorId()) && chamados.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Não é permitido mudar o setor de categoria com chamados vinculados");
        }
        Setor setor = setores.obter(entrada.setorId());
        mapper.atualizar(entrada, categoria);
        categoria.setSetor(setor);
        return mapper.toResponse(categorias.saveAndFlush(categoria));
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = obter(id);
        if (chamados.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Categoria possui chamados vinculados");
        }
        categorias.delete(categoria);
        categorias.flush();
    }
}
