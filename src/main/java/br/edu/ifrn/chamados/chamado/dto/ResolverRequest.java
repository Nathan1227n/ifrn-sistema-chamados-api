package br.edu.ifrn.chamados.chamado.dto;

import jakarta.validation.constraints.Size;

public record ResolverRequest(@Size(max = 5000) String solucao) {
}
