package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.categoria.dto.CategoriaResponse;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.chamado.model.StatusChamado;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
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
        UsuarioResponse solicitante,
        CategoriaResponse categoria,
        UsuarioResponse tecnico) {
    public static ChamadoResponse de(Chamado entidade) {
        return new ChamadoResponse(
                entidade.getId(),
                entidade.getTitulo(),
                entidade.getDescricao(),
                entidade.getLocal(),
                entidade.getPrioridade(),
                entidade.getStatus(),
                entidade.getDataAbertura(),
                entidade.getDataFechamento(),
                entidade.getSolucao(),
                UsuarioResponse.de(entidade.getSolicitante()),
                CategoriaResponse.de(entidade.getCategoria()),
                entidade.getTecnico() == null ? null : UsuarioResponse.de(entidade.getTecnico()));
    }
}
