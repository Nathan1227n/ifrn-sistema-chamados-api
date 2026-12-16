package br.edu.ifrn.chamados.chamado.dto;

import jakarta.validation.constraints.Size;

/** Sem {@code tecnicoId}: quem resolve é o técnico do token. */
public record ResolverRequest(@Size(max = 5000) String solucao) {
}
