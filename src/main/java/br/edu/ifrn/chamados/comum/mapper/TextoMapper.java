package br.edu.ifrn.chamados.comum.mapper;

import java.util.Locale;
import org.mapstruct.Named;

/** Usado pelos mappers e pelos services, que precisam do valor normalizado para checar duplicidade. */
public final class TextoMapper {
    private TextoMapper() {
    }

    @Named("aparar")
    public static String aparar(String texto) {
        return texto == null ? null : texto.trim();
    }

    @Named("maiusculo")
    public static String maiusculo(String texto) {
        return texto == null ? null : texto.trim().toUpperCase(Locale.ROOT);
    }

    @Named("minusculo")
    public static String minusculo(String texto) {
        return texto == null ? null : texto.trim().toLowerCase(Locale.ROOT);
    }
}
