package br.turtledsl.backend;

/**
 * Converte coordenadas do programa (origem no centro, y para cima) em coordenadas de tela
 * (origem no canto superior esquerdo, y para baixo). A origem do programa fica sempre no centro
 * da área. A escala só diminui quando o desenho não cabe, e nunca passa de 1.
 */
final class ConversorCoordenadas {

    /** Espaço livre entre o desenho e a borda da área, em pixels. */
    static final double MARGEM = 10;

    private final double centroX;
    private final double centroY;
    private final double escala;

    ConversorCoordenadas(Desenho.Limites limites, double largura, double altura) {
        centroX = largura / 2;
        centroY = altura / 2;
        double distanciaX = Math.max(Math.abs(limites.minimoX()), Math.abs(limites.maximoX()));
        double distanciaY = Math.max(Math.abs(limites.minimoY()), Math.abs(limites.maximoY()));
        escala = Math.min(1, Math.min(
                fator(centroX, distanciaX), fator(centroY, distanciaY)));
    }

    private static double fator(double meiaTela, double distancia) {
        if (distancia == 0) {
            return 1;
        }
        // Uma área menor que a margem ainda recebe um pixel, para a escala nunca zerar.
        return Math.max(meiaTela - MARGEM, 1) / distancia;
    }

    double escala() {
        return escala;
    }

    double x(double xPrograma) {
        return centroX + xPrograma * escala;
    }

    double y(double yPrograma) {
        return centroY - yPrograma * escala;
    }

    double espessura(double espessura) {
        return espessura * escala;
    }
}
