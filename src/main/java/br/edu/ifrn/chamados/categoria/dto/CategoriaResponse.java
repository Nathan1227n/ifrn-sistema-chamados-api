package br.edu.ifrn.chamados.categoria.dto;

import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.setor.dto.SetorResponse;

public record CategoriaResponse(Long id, String nome, String descricao, SetorResponse setor) {
    public static CategoriaResponse de(Categoria entidade) {
        return new CategoriaResponse(
                entidade.getId(),
                entidade.getNome(),
                entidade.getDescricao(),
                SetorResponse.de(entidade.getSetor()));
    }
}
