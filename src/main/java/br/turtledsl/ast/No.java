package br.turtledsl.ast;

/** Todo nó da AST sabe de onde veio, para que os erros apontem linha e coluna. */
public interface No {

    Posicao posicao();
}
