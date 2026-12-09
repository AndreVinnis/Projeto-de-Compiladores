package br.turtledsl.backend;

import br.turtledsl.ast.Programa;
import java.nio.file.Path;
import java.util.Optional;

/** Ponto de entrada do backend. */
public class Interpretador {

    /** Executa o programa e mostra o desenho. Pressupõe semântica sem erros. */
    public void executar(Programa programa, Optional<Path> saidaSvg) {
        throw new UnsupportedOperationException("Interpretador ainda não implementado");
    }
}
