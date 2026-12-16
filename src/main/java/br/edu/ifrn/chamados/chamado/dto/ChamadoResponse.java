package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.chamado.model.StatusChamado;
import java.time.LocalDateTime;

public record ChamadoResponse(
        Long id,
        String titulo,
        String descricao,
        String local,
        Prioridade prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        Long categoriaId,
        String categoriaNome,
        Long setorId,
        String setorNome,
        Long solicitanteId,
        String solicitanteNome,
        Long tecnicoId,
        String tecnicoNome) {
}
