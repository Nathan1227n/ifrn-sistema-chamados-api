package br.edu.ifrn.chamados.auth.service;

import br.edu.ifrn.chamados.auth.exception.TokenInvalidoException;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Emite e valida o JWT (HS256). O payload é só Base64URL, não é criptografado:
 * nunca coloque senha ou outro dado sensível nos claims.
 */
@Service
public class TokenService {
    private final SecretKey chave;
    private final long expiracaoMs;

    /** A chave vem de {@code JWT_SECRET} e precisa ter pelo menos 32 bytes para HS256. */
    public TokenService(@Value("${jwt.secret}") String secret, @Value("${jwt.expiracao-ms}") long expiracaoMs) {
        this.chave = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiracaoMs = expiracaoMs;
    }

    public long getExpiracaoSegundos() {
        return expiracaoMs / 1000;
    }

    public String gerarToken(Usuario usuario) {
        Date agora = new Date();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("perfil", usuario.getTipo().name())
                .issuedAt(agora)
                .expiration(new Date(agora.getTime() + expiracaoMs))
                .signWith(chave, Jwts.SIG.HS256)
                .compact();
    }

    /** Valida assinatura e expiração e devolve o email (subject). */
    public String extrairEmail(String token) {
        try {
            return Jwts.parser().verifyWith(chave).build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
        } catch (JwtException | IllegalArgumentException e) {
            throw new TokenInvalidoException("Token inválido ou expirado", e);
        }
    }
}
