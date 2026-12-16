package br.edu.ifrn.chamados.usuario.dto;

import br.edu.ifrn.chamados.setor.dto.SetorResponse;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String matricula,
        TipoUsuario tipo,
        SetorResponse setor) {
    public static UsuarioResponse de(Usuario entidade) {
        return new UsuarioResponse(
                entidade.getId(),
                entidade.getNome(),
                entidade.getEmail(),
                entidade.getMatricula(),
                entidade.getTipo(),
                entidade.getSetor() == null ? null : SetorResponse.de(entidade.getSetor()));
    }
}
