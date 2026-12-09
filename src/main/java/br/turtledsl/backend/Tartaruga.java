package br.turtledsl.backend;

import java.awt.Color;
import java.util.List;

/** Estado mutável de uma tartaruga durante a interpretação. */
public final class Tartaruga {

    private final List<Desenho.Elemento> elementos;
    private double x;
    private double y;
    private double direcao;
    private boolean canetaAbaixada = true;
    private Color cor = Color.BLACK;
    private double espessura = 1;

    public Tartaruga(List<Desenho.Elemento> elementos) {
        this(elementos, 0, 0);
    }

    public Tartaruga(List<Desenho.Elemento> elementos, double x, double y) {
        this.elementos = elementos;
        this.x = Arredondamento.arredondar(x);
        this.y = Arredondamento.arredondar(y);
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double direcao() {
        return direcao;
    }

    public boolean canetaAbaixada() {
        return canetaAbaixada;
    }

    public Color cor() {
        return cor;
    }

    public double espessura() {
        return espessura;
    }

    public void frente(double distancia) {
        mover(distancia);
    }

    public void tras(double distancia) {
        mover(-distancia);
    }

    public void girar(double graus) {
        direcao = ((direcao + graus) % 360 + 360) % 360;
    }

    public void irPara(double novoX, double novoY) {
        double xAnterior = x;
        double yAnterior = y;
        x = Arredondamento.arredondar(novoX);
        y = Arredondamento.arredondar(novoY);
        registrarSegmento(xAnterior, yAnterior);
    }

    public void levantarCaneta() {
        canetaAbaixada = false;
    }

    public void abaixarCaneta() {
        canetaAbaixada = true;
    }

    public void mudarCor(Color novaCor) {
        cor = novaCor;
    }

    public void mudarEspessura(double novaEspessura) {
        espessura = novaEspessura;
    }

    private void mover(double distancia) {
        double xAnterior = x;
        double yAnterior = y;
        double radianos = Math.toRadians(direcao);
        x = Arredondamento.arredondar(x + Math.sin(radianos) * distancia);
        y = Arredondamento.arredondar(y + Math.cos(radianos) * distancia);
        registrarSegmento(xAnterior, yAnterior);
    }

    private void registrarSegmento(double xAnterior, double yAnterior) {
        if (canetaAbaixada && (xAnterior != x || yAnterior != y)) {
            elementos.add(new Desenho.Segmento(
                    xAnterior, yAnterior, x, y, cor, espessura));
        }
    }
}
