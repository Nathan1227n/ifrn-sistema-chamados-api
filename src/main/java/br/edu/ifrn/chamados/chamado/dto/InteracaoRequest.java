package br.edu.ifrn.chamados.chamado.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Sem {@code autorId}: o autor é o usuário do token. */
public record InteracaoRequest(@NotBlank @Size(max = 5000) String texto) {
}
