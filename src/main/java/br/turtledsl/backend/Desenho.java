package br.turtledsl.backend;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Representação imutável do desenho, com os elementos na ordem em que foram produzidos. */
public record Desenho(List<Elemento> elementos, Limites limites) {

    public Desenho {
        elementos = List.copyOf(elementos);
        limites = calcularLimites(elementos);
    }

    public Desenho(List<Elemento> elementos) {
        this(List.copyOf(elementos), calcularLimites(elementos));
    }

    public sealed interface Elemento permits Segmento, Area {
    }

    public record Segmento(double x1, double y1, double x2, double y2,
                          Color cor, double espessura) implements Elemento {
    }

    public record Area(List<Ponto> vertices, Color cor) implements Elemento {
        public Area {
            vertices = List.copyOf(vertices);
        }
    }

    public record Ponto(double x, double y) {
    }

    /** Limites geométricos, incluindo metade da espessura dos segmentos. */
    public record Limites(double minimoX, double minimoY, double maximoX, double maximoY) {
        public double largura() {
            return maximoX - minimoX;
        }

        public double altura() {
            return maximoY - minimoY;
        }
    }

    private static Limites calcularLimites(List<Elemento> elementos) {
        List<Ponto> pontos = new ArrayList<>();
        for (Elemento elemento : elementos) {
            switch (elemento) {
                case Segmento s -> {
                    double margem = s.espessura() / 2;
                    pontos.add(new Ponto(s.x1() - margem, s.y1() - margem));
                    pontos.add(new Ponto(s.x1() + margem, s.y1() + margem));
                    pontos.add(new Ponto(s.x2() - margem, s.y2() - margem));
                    pontos.add(new Ponto(s.x2() + margem, s.y2() + margem));
                }
                case Area a -> pontos.addAll(a.vertices());
            }
        }
        if (pontos.isEmpty()) {
            return new Limites(0, 0, 0, 0);
        }
        double minimoX = pontos.stream().mapToDouble(Ponto::x).min().orElseThrow();
        double minimoY = pontos.stream().mapToDouble(Ponto::y).min().orElseThrow();
        double maximoX = pontos.stream().mapToDouble(Ponto::x).max().orElseThrow();
        double maximoY = pontos.stream().mapToDouble(Ponto::y).max().orElseThrow();
        return new Limites(minimoX, minimoY, maximoX, maximoY);
    }
}
