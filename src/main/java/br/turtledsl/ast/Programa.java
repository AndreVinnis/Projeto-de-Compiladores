package br.turtledsl.ast;

import java.util.List;

/**
 * Raiz da AST. Definições e comandos ficam na mesma lista, na ordem do código-fonte,
 * porque a linguagem exige declaração antes do uso.
 */
public record Programa(List<Comando> comandos) {

    public Programa {
        comandos = List.copyOf(comandos);
    }
}
