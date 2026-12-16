package br.edu.ifrn.chamados.setor.dto;

import br.edu.ifrn.chamados.setor.model.Setor;

public record SetorResponse(Long id, String nome, String sigla) {
    public static SetorResponse de(Setor entidade) {
        return new SetorResponse(entidade.getId(), entidade.getNome(), entidade.getSigla());
    }
}
