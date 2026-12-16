package br.edu.ifrn.chamados.chamado.dto;

import br.edu.ifrn.chamados.chamado.model.Interacao;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import java.time.LocalDateTime;

public record InteracaoResponse(Long id, String texto, LocalDateTime dataHora, UsuarioResponse autor) {
    public static InteracaoResponse de(Interacao entidade) {
        return new InteracaoResponse(
                entidade.getId(),
                entidade.getTexto(),
                entidade.getDataHora(),
                UsuarioResponse.de(entidade.getAutor()));
    }
}
