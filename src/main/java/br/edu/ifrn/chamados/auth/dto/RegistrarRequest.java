package br.edu.ifrn.chamados.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Sem campo {@code tipo} de propósito: o cadastro público cria sempre um SOLICITANTE (evita overposting).
 * A senha vai até 72 caracteres, o limite do BCrypt.
 */
public record RegistrarRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String senha,
        @NotBlank @Size(max = 30) String matricula) {
}
