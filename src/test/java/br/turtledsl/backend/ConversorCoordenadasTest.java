package br.turtledsl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConversorCoordenadasTest {

    @Test
    void desenhoQueCabeMantemEscalaUmComOrigemNoCentroEYInvertido() {
        var conversor = new ConversorCoordenadas(new Desenho.Limites(-50, -50, 50, 50), 400, 300);

        assertEquals(1, conversor.escala());
        assertEquals(200, conversor.x(0));
        assertEquals(150, conversor.y(0));
        assertEquals(210, conversor.x(10));
        assertEquals(140, conversor.y(10));
        assertEquals(160, conversor.y(-10));
        assertEquals(3, conversor.espessura(3));
    }

    @Test
    void desenhoLargoDemaisReduzAEscalaPelaMaiorDistanciaAteAOrigem() {
        // Distância horizontal 780 para meia largura útil de 390: escala 0,5.
        var conversor = new ConversorCoordenadas(new Desenho.Limites(-100, -10, 780, 90), 800, 600);

        assertEquals(0.5, conversor.escala());
        assertEquals(400, conversor.x(0));
        assertEquals(300, conversor.y(0));
        assertEquals(790, conversor.x(780));
        assertEquals(255, conversor.y(90));
        assertEquals(2, conversor.espessura(4));
    }

    @Test
    void desenhoAltoDemaisUsaODistanciaVertical() {
        var conversor = new ConversorCoordenadas(new Desenho.Limites(-10, -580, 10, 0), 800, 600);

        assertEquals(0.5, conversor.escala());
        assertEquals(590, conversor.y(-580));
    }

    @Test
    void desenhoSoDeUmLadoDaOrigemContinuaComAOrigemNoCentro() {
        var conversor = new ConversorCoordenadas(new Desenho.Limites(-390, -290, -300, -200), 800, 600);

        assertEquals(1, conversor.escala());
        assertEquals(400, conversor.x(0));
        assertEquals(10, conversor.x(-390));
        assertEquals(590, conversor.y(-290));
    }

    @Test
    void desenhoPequenoNuncaEAmpliado() {
        var conversor = new ConversorCoordenadas(new Desenho.Limites(-1, -1, 1, 1), 800, 600);

        assertEquals(1, conversor.escala());
    }

    @Test
    void desenhoVazioTemEscalaUm() {
        var conversor = new ConversorCoordenadas(new Desenho.Limites(0, 0, 0, 0), 800, 600);

        assertEquals(1, conversor.escala());
        assertEquals(400, conversor.x(0));
        assertEquals(300, conversor.y(0));
    }

    @Test
    void areaMenorQueAMargemNaoZeraAEscala() {
        var conversor = new ConversorCoordenadas(new Desenho.Limites(-5, -5, 5, 5), 10, 10);

        assertTrue(conversor.escala() > 0);
    }
}
