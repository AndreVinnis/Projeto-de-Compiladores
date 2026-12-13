package br.turtledsl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExportadorSvgTest {

    private static final Color PRETO = Color.BLACK;

    @Test
    void quadradoTemYInvertidoEViewBoxComMargem() {
        var desenho = new Desenho(List.of(
                new Desenho.Segmento(0, 0, 0, 10, PRETO, 2),
                new Desenho.Segmento(0, 10, 10, 10, PRETO, 2),
                new Desenho.Segmento(10, 10, 10, 0, PRETO, 2),
                new Desenho.Segmento(10, 0, 0, 0, PRETO, 2)));

        String svg = ExportadorSvg.gerar(desenho);

        // Limites de -1 a 11 nos dois eixos (meia espessura), mais 10 de margem.
        assertTrue(svg.contains("width=\"32\" height=\"32\" viewBox=\"-11 -21 32 32\""), svg);
        assertTrue(svg.contains("<rect x=\"-11\" y=\"-21\" width=\"32\" height=\"32\" fill=\"#FFFFFF\"/>"), svg);
        assertTrue(svg.contains("stroke-linecap=\"round\" stroke-linejoin=\"round\""), svg);
        assertTrue(svg.contains(
                "<line x1=\"0\" y1=\"0\" x2=\"0\" y2=\"-10\" stroke=\"#000000\" stroke-width=\"2\"/>"), svg);
        assertTrue(svg.contains(
                "<line x1=\"0\" y1=\"-10\" x2=\"10\" y2=\"-10\" stroke=\"#000000\" stroke-width=\"2\"/>"), svg);
        assertTrue(svg.contains(
                "<line x1=\"10\" y1=\"-10\" x2=\"10\" y2=\"0\" stroke=\"#000000\" stroke-width=\"2\"/>"), svg);
        assertTrue(svg.contains(
                "<line x1=\"10\" y1=\"0\" x2=\"0\" y2=\"0\" stroke=\"#000000\" stroke-width=\"2\"/>"), svg);
        assertTrue(svg.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<svg "), svg);
        assertTrue(svg.endsWith("</svg>\n"), svg);
    }

    @Test
    void areaViraPoligonoPreenchidoSemContorno() {
        var desenho = new Desenho(List.of(new Desenho.Area(List.of(
                new Desenho.Ponto(0, 0), new Desenho.Ponto(30, 0), new Desenho.Ponto(0, 40.5)),
                new Color(255, 136, 0))));

        String svg = ExportadorSvg.gerar(desenho);

        assertTrue(svg.contains("<polygon points=\"0,0 30,0 0,-40.5\" fill=\"#FF8800\"/>"), svg);
        assertFalse(svg.substring(svg.indexOf("<polygon")).contains("stroke="), svg);
    }

    @Test
    void elementosSaemNaOrdemDoDesenho() {
        var desenho = new Desenho(List.of(
                new Desenho.Segmento(0, 0, 5, 0, Color.RED, 1),
                new Desenho.Area(List.of(new Desenho.Ponto(0, 0), new Desenho.Ponto(5, 0),
                        new Desenho.Ponto(5, 5)), Color.GREEN),
                new Desenho.Segmento(0, 0, 0, 5, Color.BLUE, 1)));

        String svg = ExportadorSvg.gerar(desenho);

        int vermelho = svg.indexOf("stroke=\"#FF0000\"");
        int area = svg.indexOf("<polygon");
        int azul = svg.indexOf("stroke=\"#0000FF\"");
        assertTrue(vermelho > 0 && vermelho < area && area < azul, svg);
    }

    @Test
    void desenhoVazioTemTamanhoPadraoCentradoNaOrigem() {
        String svg = ExportadorSvg.gerar(new Desenho(List.of()));

        assertTrue(svg.contains("width=\"400\" height=\"400\" viewBox=\"-200 -200 400 400\""), svg);
        assertTrue(svg.contains("fill=\"#FFFFFF\""), svg);
        assertFalse(svg.contains("<line"), svg);
        assertFalse(svg.contains("<polygon"), svg);
    }

    @Test
    void areaComUmVerticeEIgnoradaENaoZeraOViewBox() {
        // fill sem movimento: limites com largura e altura zero e lista não vazia.
        var desenho = new Desenho(List.of(
                new Desenho.Area(List.of(new Desenho.Ponto(50, 50)), Color.YELLOW)));

        String svg = ExportadorSvg.gerar(desenho);

        assertFalse(svg.contains("<polygon"), svg);
        assertTrue(svg.contains("viewBox=\"-200 -200 400 400\""), svg);
    }

    @Test
    void segmentoDeComprimentoZeroNaoZeraOViewBox() {
        var desenho = new Desenho(List.of(new Desenho.Segmento(3, 4, 3, 4, PRETO, 1)));

        String svg = ExportadorSvg.gerar(desenho);

        assertTrue(svg.contains("viewBox=\"-7.5 -14.5 21 21\""), svg);
    }

    @Test
    void numerosSemNotacaoCientificaNemZerosInuteis() {
        var desenho = new Desenho(List.of(
                new Desenho.Segmento(0.1 + 0.2, -0.0, 1e7, 0.00001, PRETO, 1.5)));

        String svg = ExportadorSvg.gerar(desenho);

        assertTrue(svg.contains(
                "x1=\"0.3\" y1=\"0\" x2=\"10000000\" y2=\"-0.00001\" stroke=\"#000000\" stroke-width=\"1.5\""),
                svg);
        assertFalse(svg.matches("(?s).*\\d[eE][+-]?\\d.*"), svg);
    }

    @Test
    void gravaEmUtf8(@TempDir Path pasta) throws IOException {
        var desenho = new Desenho(List.of(new Desenho.Segmento(0, 0, 10, 0, PRETO, 1)));
        Path arquivo = pasta.resolve("saida.svg");

        ExportadorSvg.gravar(desenho, arquivo);

        assertEquals(ExportadorSvg.gerar(desenho), Files.readString(arquivo, StandardCharsets.UTF_8));
    }
}
