package br.turtledsl.ast;

import java.util.List;

/**
 * Expressões da linguagem. Parênteses não geram nó, pois o agrupamento já está na
 * forma da árvore.
 *
 * <p>A {@code posicao} é a do primeiro token, exceto em {@link Binaria}, que usa a do
 * operador (assim uma divisão por zero aponta para o {@code /}).
 */
public sealed interface Expressao extends No {

    record LiteralInt(Posicao posicao, int valor) implements Expressao {
    }

    /** O tipo {@code float} da linguagem é representado por {@code double}. */
    record LiteralFloat(Posicao posicao, double valor) implements Expressao {
    }

    /**
     * Texto sem as aspas e com os escapes já resolvidos. Pode virar cor quando o
     * contexto esperar {@code color}.
     */
    record LiteralString(Posicao posicao, String valor) implements Expressao {
    }

    record LiteralBool(Posicao posicao, boolean valor) implements Expressao {
    }

    record Variavel(Posicao posicao, String nome) implements Expressao {
    }

    /** Chamada de função do usuário ou embutida. A posição é a do nome. */
    record Chamada(Posicao posicao, String nome, List<Expressao> argumentos) implements Expressao {
        public Chamada {
            argumentos = List.copyOf(argumentos);
        }
    }

    record Unaria(Posicao posicao, OperadorUnario operador, Expressao operando)
            implements Expressao {
    }

    record Binaria(Posicao posicao, OperadorBinario operador, Expressao esquerda,
                   Expressao direita) implements Expressao {
    }

    enum OperadorUnario {
        NEGACAO("-"), NAO("!");

        private final String simbolo;

        OperadorUnario(String simbolo) {
            this.simbolo = simbolo;
        }

        public String simbolo() {
            return simbolo;
        }
    }

    enum OperadorBinario {
        OU("||"), E("&&"),
        IGUAL("=="), DIFERENTE("!="),
        MENOR("<"), MENOR_IGUAL("<="), MAIOR(">"), MAIOR_IGUAL(">="),
        SOMA("+"), SUBTRACAO("-"),
        MULTIPLICACAO("*"), DIVISAO("/"), RESTO("%");

        private final String simbolo;

        OperadorBinario(String simbolo) {
            this.simbolo = simbolo;
        }

        public String simbolo() {
            return simbolo;
        }
    }
}
