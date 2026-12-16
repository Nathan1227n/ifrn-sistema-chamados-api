package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.chamado.model.StatusChamado;
import br.edu.ifrn.chamados.usuario.model.Usuario;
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
    public static ChamadoResponse de(Chamado entidade) {
        Categoria categoria = entidade.getCategoria();
        Usuario solicitante = entidade.getSolicitante();
        Usuario tecnico = entidade.getTecnico();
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
                categoria.getId(),
                categoria.getNome(),
                categoria.getSetor().getId(),
                categoria.getSetor().getNome(),
                solicitante.getId(),
                solicitante.getNome(),
                tecnico == null ? null : tecnico.getId(),
                tecnico == null ? null : tecnico.getNome());
    }
}
