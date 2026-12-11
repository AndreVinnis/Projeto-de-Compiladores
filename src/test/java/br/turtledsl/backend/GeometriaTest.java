package br.turtledsl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Color;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class GeometriaTest {

    @Test
    void frenteNaDirecaoZeroSobeERegistraSegmento() {
        var elementos = new ArrayList<Desenho.Elemento>();
        var tartaruga = new Tartaruga(elementos);

        tartaruga.frente(10);

        assertEquals(0, tartaruga.x());
        assertEquals(10, tartaruga.y());
        assertEquals(new Desenho.Segmento(0, 0, 0, 10, Color.BLACK, 1),
                elementos.get(0));
    }

    @Test
    void girarNoventaEFazerFrenteVaiParaDireita() {
        var tartaruga = new Tartaruga(new ArrayList<>());

        tartaruga.girar(90);
        tartaruga.frente(5);

        assertEquals(5, tartaruga.x());
        assertEquals(0, tartaruga.y());
    }

    @Test
    void trasVaiContraADirecaoAtual() {
        var tartaruga = new Tartaruga(new ArrayList<>());

        tartaruga.tras(3);

        assertEquals(0, tartaruga.x());
        assertEquals(-3, tartaruga.y());
    }

    @Test
    void gotoMoveERegistraSegmento() {
        var elementos = new ArrayList<Desenho.Elemento>();
        var tartaruga = new Tartaruga(elementos);

        tartaruga.irPara(4, -2);

        assertEquals(4, tartaruga.x());
        assertEquals(-2, tartaruga.y());
        assertEquals(new Desenho.Segmento(0, 0, 4, -2, Color.BLACK, 1),
                elementos.get(0));
    }

    @Test
    void canetaLevantadaNaoRegistraSegmento() {
        var elementos = new ArrayList<Desenho.Elemento>();
        var tartaruga = new Tartaruga(elementos);

        tartaruga.levantarCaneta();
        tartaruga.frente(10);

        assertEquals(0, elementos.size());
    }

    @Test
    void limitesIncluemEspessuraEAreas() {
        var desenho = new Desenho(java.util.List.of(
                new Desenho.Segmento(0, 0, 2, 0, Color.BLACK, 2),
                new Desenho.Area(java.util.List.of(
                        new Desenho.Ponto(-3, 1), new Desenho.Ponto(-1, 4)), Color.RED)));

        assertEquals(new Desenho.Limites(-3, -1, 3, 4), desenho.limites());
    }

    @Test
    void arredondaParaCincoCasasComMetadeParaLongeDoZero() {
        assertEquals(0.33333, Arredondamento.arredondar(1.0 / 3));
        assertEquals(0.66667, Arredondamento.arredondar(2.0 / 3));
        assertEquals(-1.23457, Arredondamento.arredondar(-1.234565));
        assertEquals(1.23457, Arredondamento.arredondar(1.234565));
    }
}
