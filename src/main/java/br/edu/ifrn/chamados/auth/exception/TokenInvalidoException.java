package br.edu.ifrn.chamados.auth.exception;

public class TokenInvalidoException extends RuntimeException {
    public TokenInvalidoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
