package br.edu.ifrn.chamados.auth.exception;

/** Token JWT ausente, malformado, com assinatura inválida ou expirado. */
public class TokenInvalidoException extends RuntimeException {
    public TokenInvalidoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
