package br.edu.ifrn.chamados.usuario.dto;

import br.edu.ifrn.chamados.usuario.model.TipoUsuario;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String matricula,
        TipoUsuario tipo,
        Long setorId,
        String setorNome,
        boolean ativo) {
}
