package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.chamado.model.Interacao;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResposta;
import java.time.LocalDateTime;

public record InteracaoResposta(Long id, String texto, LocalDateTime dataHora, UsuarioResposta autor) {
    public static InteracaoResposta de(Interacao entidade) {
        return new InteracaoResposta(
                entidade.getId(),
                entidade.getTexto(),
                entidade.getDataHora(),
                UsuarioResposta.de(entidade.getAutor()));
    }
}
