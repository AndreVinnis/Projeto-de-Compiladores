package br.turtledsl.backend;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Pinta o desenho em qualquer Graphics2D, sem depender de janela. */
final class PintorDesenho {

    private PintorDesenho() {
    }

    /** Pinta o fundo branco e os elementos, na ordem, em uma área de largura x altura pixels. */
    static void pintar(Desenho desenho, Graphics2D g, int largura, int altura) {
        Desenho visiveis = ElementosVisiveis.de(desenho);
        var conversor = new ConversorCoordenadas(visiveis.limites(), largura, altura);

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, largura, altura);

        for (Desenho.Elemento elemento : visiveis.elementos()) {
            switch (elemento) {
                case Desenho.Segmento s -> {
                    g.setColor(s.cor());
                    g.setStroke(new BasicStroke((float) conversor.espessura(s.espessura()),
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Line2D.Double(conversor.x(s.x1()), conversor.y(s.y1()),
                            conversor.x(s.x2()), conversor.y(s.y2())));
                }
                case Desenho.Area a -> {
                    g.setColor(a.cor());
                    g.fill(caminho(a.vertices(), conversor));
                }
            }
        }
    }

    private static Path2D caminho(List<Desenho.Ponto> vertices, ConversorCoordenadas conversor) {
        var caminho = new Path2D.Double();
        Desenho.Ponto primeiro = vertices.get(0);
        caminho.moveTo(conversor.x(primeiro.x()), conversor.y(primeiro.y()));
        for (Desenho.Ponto ponto : vertices.subList(1, vertices.size())) {
            caminho.lineTo(conversor.x(ponto.x()), conversor.y(ponto.y()));
        }
        caminho.closePath();
        return caminho;
    }
}
