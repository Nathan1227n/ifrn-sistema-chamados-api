package br.edu.ifrn.chamados.usuario.dto;

import br.edu.ifrn.chamados.setor.dto.SetorResposta;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;

public record UsuarioResposta(
        Long id,
        String nome,
        String email,
        String matricula,
        TipoUsuario tipo,
        SetorResposta setor) {
    public static UsuarioResposta de(Usuario entidade) {
        return new UsuarioResposta(
                entidade.getId(),
                entidade.getNome(),
                entidade.getEmail(),
                entidade.getMatricula(),
                entidade.getTipo(),
                entidade.getSetor() == null ? null : SetorResposta.de(entidade.getSetor()));
    }
}
