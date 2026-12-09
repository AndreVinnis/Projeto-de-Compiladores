package br.turtledsl.lang;

import java.awt.Color;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Cores que um literal de string pode representar. */
public final class Cores {

    private static final Pattern HEXADECIMAL = Pattern.compile("#[0-9a-fA-F]{6}");

    private static final Map<String, Color> NOMES = Map.ofEntries(
            Map.entry("black", new Color(0x000000)),
            Map.entry("white", new Color(0xFFFFFF)),
            Map.entry("red", new Color(0xFF0000)),
            Map.entry("green", new Color(0x008000)),
            Map.entry("blue", new Color(0x0000FF)),
            Map.entry("yellow", new Color(0xFFFF00)),
            Map.entry("orange", new Color(0xFFA500)),
            Map.entry("purple", new Color(0x800080)),
            Map.entry("pink", new Color(0xFFC0CB)),
            Map.entry("brown", new Color(0xA52A2A)),
            Map.entry("gray", new Color(0x808080)),
            Map.entry("cyan", new Color(0x00FFFF)),
            Map.entry("magenta", new Color(0xFF00FF)));

    private Cores() {
    }

    /** Converte um nome de cor (minúsculas) ou {@code #RRGGBB}. Vazio se inválida. */
    public static Optional<Color> deTexto(String texto) {
        if (HEXADECIMAL.matcher(texto).matches()) {
            return Optional.of(Color.decode(texto));
        }
        return Optional.ofNullable(NOMES.get(texto));
    }
}
