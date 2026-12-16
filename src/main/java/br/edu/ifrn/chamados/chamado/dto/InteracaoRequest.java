package br.edu.ifrn.chamados.chamado.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InteracaoRequest(@NotBlank @Size(max = 5000) String texto) {
}
