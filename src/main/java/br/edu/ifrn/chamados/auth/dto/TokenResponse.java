package br.edu.ifrn.chamados.auth.dto;

/** {@code tipo} é sempre "Bearer": o cliente envia {@code Authorization: Bearer <token>}. */
public record TokenResponse(String token, String tipo, long expiraEmSegundos) {
    public static TokenResponse bearer(String token, long expiraEmSegundos) {
        return new TokenResponse(token, "Bearer", expiraEmSegundos);
    }
}
