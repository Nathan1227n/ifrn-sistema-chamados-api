package br.edu.ifrn.chamados.chamado.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CancelarRequest(@NotNull @Positive Long solicitanteId) {
}
