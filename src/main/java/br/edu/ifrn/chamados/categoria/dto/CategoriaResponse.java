package br.edu.ifrn.chamados.categoria.dto;

public record CategoriaResponse(Long id, String nome, String descricao, Long setorId, String setorNome) {
}
