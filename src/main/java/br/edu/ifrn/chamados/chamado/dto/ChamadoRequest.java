package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.chamado.model.Prioridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Sem {@code solicitanteId}: o solicitante é o usuário do token. */
public record ChamadoRequest(
        @NotBlank @Size(max = 160) String titulo,
        @NotBlank @Size(max = 5000) String descricao,
        @NotBlank @Size(max = 200) String local,
        Prioridade prioridade,
        @NotNull @Positive Long categoriaId) {
}
