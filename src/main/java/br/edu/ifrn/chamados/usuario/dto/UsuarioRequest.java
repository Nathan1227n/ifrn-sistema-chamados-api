package br.edu.ifrn.chamados.usuario.dto;

import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 30) String matricula,
        @NotBlank @Size(min = 8, max = 72) String senha,
        @NotNull TipoUsuario tipo,
        @Positive Long setorId) {
}
