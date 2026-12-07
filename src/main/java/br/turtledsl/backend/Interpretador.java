package br.turtledsl.backend;

import br.turtledsl.ast.Programa;
import br.turtledsl.errors.ErroExecucaoException;
import java.nio.file.Path;
import java.util.Optional;

/** Ponto de entrada do backend. */
public class Interpretador {

    /**
     * Executa o programa e mostra o desenho. Pressupõe que a análise semântica não
     * encontrou erros.
     *
     * @param saidaSvg destino da opção {@code --svg}, se ela foi informada
     * @throws ErroExecucaoException em erro que só se conhece durante a execução
     */
    public void executar(Programa programa, Optional<Path> saidaSvg) {
        throw new UnsupportedOperationException("Interpretador ainda não implementado");
    }
}
