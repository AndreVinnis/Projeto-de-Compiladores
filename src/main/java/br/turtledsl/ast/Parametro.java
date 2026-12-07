package br.turtledsl.ast;

import br.turtledsl.lang.Tipo;

/** Parâmetro de uma definição. A posição é a do tipo. */
public record Parametro(Posicao posicao, Tipo tipo, String nome) implements No {
}
