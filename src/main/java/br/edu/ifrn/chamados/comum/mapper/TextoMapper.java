package br.edu.ifrn.chamados.comum.mapper;

import java.util.Locale;
import org.mapstruct.Named;

/**
 * Normalizações de texto reaproveitadas pelos mappers via {@code qualifiedByName}.
 * Os services usam os mesmos métodos quando precisam do valor normalizado antes do
 * mapeamento (ex.: checar se a sigla ou o email já existem).
 */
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
