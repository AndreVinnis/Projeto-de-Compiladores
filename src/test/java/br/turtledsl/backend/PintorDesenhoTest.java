package br.turtledsl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pinta em um BufferedImage: nenhuma janela é aberta. */
class PintorDesenhoTest {

    private static final int BRANCO = 0xFFFFFF;

    @Test
    void testesRodamSemAmbienteGrafico() {
        // Configurado no surefire, para que nenhum teste consiga abrir janela.
        assertTrue(GraphicsEnvironment.isHeadless());
    }

    @Test
    void segmentoFicaNaPosicaoComYInvertido() {
        // Segmento vertical de (20, 0) a (20, 30): na tela, x = 120 e y de 50 a 20.
        var imagem = pintar(new Desenho(List.of(
                new Desenho.Segmento(20, 0, 20, 30, Color.RED, 4))), 200, 100);

        assertEquals(0xFF0000, cor(imagem, 120, 30));
        assertEquals(BRANCO, cor(imagem, 120, 60));
        assertEquals(BRANCO, cor(imagem, 80, 30));
        assertEquals(BRANCO, cor(imagem, 0, 0));
    }

    @Test
    void areaEPreenchidaEOTracoPosteriorFicaPorCima() {
        var imagem = pintar(new Desenho(List.of(
                new Desenho.Area(List.of(new Desenho.Ponto(0, 0), new Desenho.Ponto(40, 0),
                        new Desenho.Ponto(40, 40), new Desenho.Ponto(0, 40)), Color.GREEN),
                new Desenho.Segmento(0, 20, 40, 20, Color.BLUE, 4))), 200, 100);

        assertEquals(0x00FF00, cor(imagem, 110, 40));
        assertEquals(0x0000FF, cor(imagem, 120, 30));
        assertEquals(BRANCO, cor(imagem, 90, 40));
    }

    @Test
    void areaComMenosDeTresVerticesEIgnorada() {
        var imagem = pintar(new Desenho(List.of(
                new Desenho.Area(List.of(new Desenho.Ponto(0, 0), new Desenho.Ponto(40, 0)),
                        Color.GREEN))), 200, 100);

        for (int x = 0; x < 200; x++) {
            for (int y = 0; y < 100; y++) {
                assertEquals(BRANCO, cor(imagem, x, y));
            }
        }
    }

    @Test
    void desenhoGrandeEReduzidoComAEspessura() {
        // Distância 1050 (com meia espessura) para meia largura útil de 90: espessura perto de 8,6.
        var imagem = pintar(new Desenho(List.of(
                new Desenho.Segmento(-1000, 0, 1000, 0, Color.BLACK, 100))), 200, 100);

        assertEquals(0x000000, cor(imagem, 100, 50));
        assertEquals(0x000000, cor(imagem, 100, 47));
        assertEquals(BRANCO, cor(imagem, 100, 40));
        assertEquals(BRANCO, cor(imagem, 2, 50));
    }

    private static BufferedImage pintar(Desenho desenho, int largura, int altura) {
        var imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        var g = imagem.createGraphics();
        try {
            PintorDesenho.pintar(desenho, g, largura, altura);
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private static int cor(BufferedImage imagem, int x, int y) {
        return imagem.getRGB(x, y) & 0xFFFFFF;
    }
}
