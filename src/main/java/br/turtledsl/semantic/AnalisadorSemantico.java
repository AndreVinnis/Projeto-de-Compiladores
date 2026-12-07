package br.turtledsl.semantic;

import br.turtledsl.ast.Programa;
import br.turtledsl.errors.Erro;
import java.util.List;

/** Ponto de entrada da análise semântica. */
public class AnalisadorSemantico {

    /**
     * Confere declarações, escopos, tipos, chamadas e retornos (README, seção 5).
     *
     * @return todos os erros encontrados, ou lista vazia se o programa for válido
     */
    public List<Erro> analisar(Programa programa) {
        throw new UnsupportedOperationException("Análise semântica ainda não implementada");
    }
}
