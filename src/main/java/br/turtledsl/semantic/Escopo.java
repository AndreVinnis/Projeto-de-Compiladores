package br.turtledsl.semantic;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Um nível da tabela de símbolos. A busca sobe pelos escopos externos. */
final class Escopo {

    private final Escopo pai;
    private final Map<String, Simbolo> simbolos = new HashMap<>();

    /** {@code pai} é nulo no escopo global. */
    Escopo(Escopo pai) {
        this.pai = pai;
    }

    /** Declara o nome neste escopo. Devolve {@code false} se ele já existia aqui. */
    boolean declarar(String nome, Simbolo simbolo) {
        return simbolos.putIfAbsent(nome, simbolo) == null;
    }

    Optional<Simbolo> buscar(String nome) {
        for (Escopo escopo = this; escopo != null; escopo = escopo.pai) {
            Simbolo simbolo = escopo.simbolos.get(nome);
            if (simbolo != null) {
                return Optional.of(simbolo);
            }
        }
        return Optional.empty();
    }
}
