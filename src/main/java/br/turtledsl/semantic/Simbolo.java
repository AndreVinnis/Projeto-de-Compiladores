package br.turtledsl.semantic;

import br.turtledsl.lang.Tipo;
import java.util.List;
import java.util.Optional;

/** O que um nome designa em um escopo. Variáveis e funções dividem o mesmo espaço de nomes. */
sealed interface Simbolo {

    record Variavel(Tipo tipo) implements Simbolo {
    }

    /** {@code retorno} vazio indica um procedimento. */
    record Funcao(Optional<Tipo> retorno, List<Tipo> parametros) implements Simbolo {
    }
}
