package br.edu.ifrn.chamados.categoria.dto;

import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.setor.dto.SetorResposta;

public record CategoriaResposta(Long id, String nome, String descricao, SetorResposta setor) {
    public static CategoriaResposta de(Categoria entidade) {
        return new CategoriaResposta(
                entidade.getId(),
                entidade.getNome(),
                entidade.getDescricao(),
                SetorResposta.de(entidade.getSetor()));
    }
}
