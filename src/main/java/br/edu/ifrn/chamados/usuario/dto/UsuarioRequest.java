package br.edu.ifrn.chamados.usuario.dto;

import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;

/**
 * {@code senha} é obrigatória no cadastro (grupo {@link Criacao}) e opcional na edição: no PUT, ausente
 * ou vazia mantém a senha atual. Quando informada, precisa ter de 8 a 72 caracteres (limite do BCrypt).
 */
public record UsuarioRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 30) String matricula,
        @NotBlank(groups = Criacao.class) @Pattern(regexp = "|.{8,72}", message = "deve ter de 8 a 72 caracteres") String senha,
        @NotNull TipoUsuario tipo,
        @Positive Long setorId) {

    /** Validações do POST: as padrão mais a senha obrigatória. */
    public interface Criacao extends Default {
    }
}
