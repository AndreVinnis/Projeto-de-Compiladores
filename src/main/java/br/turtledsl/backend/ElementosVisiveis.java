package br.turtledsl.backend;

/** Elementos que aparecem na saída gráfica: uma área com menos de 3 vértices não delimita região. */
final class ElementosVisiveis {

    private ElementosVisiveis() {
    }

    static Desenho de(Desenho desenho) {
        return new Desenho(desenho.elementos().stream()
                .filter(ElementosVisiveis::visivel)
                .toList());
    }

    static boolean visivel(Desenho.Elemento elemento) {
        return !(elemento instanceof Desenho.Area area) || area.vertices().size() >= 3;
    }
}
