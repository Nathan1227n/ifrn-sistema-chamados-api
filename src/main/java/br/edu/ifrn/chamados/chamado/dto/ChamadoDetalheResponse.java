package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.chamado.model.Chamado;
import java.util.List;

public record ChamadoDetalheResponse(ChamadoResponse chamado, List<InteracaoResponse> interacoes) {
    public static ChamadoDetalheResponse de(Chamado chamado) {
        return new ChamadoDetalheResponse(ChamadoResponse.de(chamado),
                chamado.getInteracoes().stream().map(InteracaoResponse::de).toList());
    }
}
