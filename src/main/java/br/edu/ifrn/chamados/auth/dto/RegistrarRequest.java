package br.edu.ifrn.chamados.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cadastro público. Não tem campo {@code tipo} de propósito: quem se registra é sempre SOLICITANTE,
 * e um {@code "tipo": "ADMIN"} enviado no corpo é simplesmente ignorado (proteção contra overposting).
 * A senha segue o mesmo limite do cadastro de usuários: 8 a 72 caracteres (72 é o limite do BCrypt).
 */
public record RegistrarRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String senha,
        @NotBlank @Size(max = 30) String matricula) {
}
