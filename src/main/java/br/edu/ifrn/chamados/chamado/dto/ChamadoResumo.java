package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.categoria.dto.CategoriaResposta;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.chamado.model.StatusChamado;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResposta;
import java.time.LocalDateTime;

public record ChamadoResumo(
        Long id,
        String titulo,
        String descricao,
        String local,
        Prioridade prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        UsuarioResposta solicitante,
        CategoriaResposta categoria,
        UsuarioResposta tecnico) {
    public static ChamadoResumo de(Chamado entidade) {
        return new ChamadoResumo(
                entidade.getId(),
                entidade.getTitulo(),
                entidade.getDescricao(),
                entidade.getLocal(),
                entidade.getPrioridade(),
                entidade.getStatus(),
                entidade.getDataAbertura(),
                entidade.getDataFechamento(),
                entidade.getSolucao(),
                UsuarioResposta.de(entidade.getSolicitante()),
                CategoriaResposta.de(entidade.getCategoria()),
                entidade.getTecnico() == null ? null : UsuarioResposta.de(entidade.getTecnico()));
    }
}
