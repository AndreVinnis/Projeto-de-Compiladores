package br.turtledsl.backend;

import java.awt.Color;
import java.io.IOException;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Converte o desenho em SVG. O programa tem y para cima e o SVG, para baixo, por isso o y é
 * invertido. Uma unidade do programa corresponde a uma unidade do SVG.
 */
public final class ExportadorSvg {

    /** Espaço em volta do desenho, em unidades do programa. */
    static final double MARGEM = 10;
    /** Lado do quadrado, centrado na origem, usado quando nada é desenhado. */
    static final double TAMANHO_PADRAO = 400;

    private final DecimalFormat formato =
            new DecimalFormat("0.#####", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private final StringBuilder svg = new StringBuilder();

    private ExportadorSvg() {
        formato.setRoundingMode(RoundingMode.HALF_UP);
        formato.setGroupingUsed(false);
    }

    /** Devolve o texto SVG do desenho, com os elementos na ordem em que foram produzidos. */
    public static String gerar(Desenho desenho) {
        return new ExportadorSvg().escrever(ElementosVisiveis.de(desenho));
    }

    /** Grava o SVG do desenho em UTF-8, substituindo o arquivo se ele existir. */
    public static void gravar(Desenho desenho, Path destino) throws IOException {
        Files.writeString(destino, gerar(desenho), StandardCharsets.UTF_8);
    }

    private String escrever(Desenho desenho) {
        double x;
        double y;
        double largura;
        double altura;
        if (desenho.elementos().isEmpty()) {
            x = -TAMANHO_PADRAO / 2;
            y = -TAMANHO_PADRAO / 2;
            largura = TAMANHO_PADRAO;
            altura = TAMANHO_PADRAO;
        } else {
            Desenho.Limites limites = desenho.limites();
            x = limites.minimoX() - MARGEM;
            y = -limites.maximoY() - MARGEM;
            largura = limites.largura() + 2 * MARGEM;
            altura = limites.altura() + 2 * MARGEM;
        }

        svg.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\"")
                .append(" width=\"").append(numero(largura))
                .append("\" height=\"").append(numero(altura))
                .append("\" viewBox=\"").append(numero(x)).append(' ').append(numero(y))
                .append(' ').append(numero(largura)).append(' ').append(numero(altura))
                .append("\">\n");
        svg.append("  <rect x=\"").append(numero(x)).append("\" y=\"").append(numero(y))
                .append("\" width=\"").append(numero(largura))
                .append("\" height=\"").append(numero(altura))
                .append("\" fill=\"#FFFFFF\"/>\n");
        svg.append("  <g stroke-linecap=\"round\" stroke-linejoin=\"round\">\n");
        for (Desenho.Elemento elemento : desenho.elementos()) {
            switch (elemento) {
                case Desenho.Segmento s -> svg.append("    <line x1=\"").append(numero(s.x1()))
                        .append("\" y1=\"").append(numero(-s.y1()))
                        .append("\" x2=\"").append(numero(s.x2()))
                        .append("\" y2=\"").append(numero(-s.y2()))
                        .append("\" stroke=\"").append(cor(s.cor()))
                        .append("\" stroke-width=\"").append(numero(s.espessura()))
                        .append("\"/>\n");
                case Desenho.Area a -> {
                    svg.append("    <polygon points=\"");
                    for (int i = 0; i < a.vertices().size(); i++) {
                        Desenho.Ponto ponto = a.vertices().get(i);
                        if (i > 0) {
                            svg.append(' ');
                        }
                        svg.append(numero(ponto.x())).append(',').append(numero(-ponto.y()));
                    }
                    svg.append("\" fill=\"").append(cor(a.cor())).append("\"/>\n");
                }
            }
        }
        svg.append("  </g>\n");
        svg.append("</svg>\n");
        return svg.toString();
    }

    private String numero(double valor) {
        String texto = formato.format(valor);
        return texto.equals("-0") ? "0" : texto;
    }

    private static String cor(Color cor) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", cor.getRed(), cor.getGreen(), cor.getBlue());
    }
}
