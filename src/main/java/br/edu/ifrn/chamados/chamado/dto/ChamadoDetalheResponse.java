package br.edu.ifrn.chamados.chamado.dto;

import java.util.List;

public record ChamadoDetalheResponse(ChamadoResponse chamado, List<InteracaoResponse> interacoes) {
}
