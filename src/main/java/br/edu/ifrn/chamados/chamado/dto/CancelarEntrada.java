package br.edu.ifrn.chamados.chamado.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CancelarEntrada(@NotNull @Positive Long solicitanteId) {
}
