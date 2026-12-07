package br.turtledsl.lang;

import static br.turtledsl.lang.Tipo.COLOR;
import static br.turtledsl.lang.Tipo.FLOAT;
import static br.turtledsl.lang.Tipo.INT;
import static br.turtledsl.lang.Tipo.TURTLE;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Assinaturas das funções embutidas. Um parâmetro {@code float} também aceita
 * {@code int}, pela regra geral de promoção.
 */
public enum Embutida {
    SIN("sin", FLOAT, FLOAT),
    COS("cos", FLOAT, FLOAT),
    SQRT("sqrt", FLOAT, FLOAT),
    RANDOM("random", FLOAT, FLOAT, FLOAT),
    POSX("posx", FLOAT),
    POSY("posy", FLOAT),
    HEADING("heading", FLOAT),
    RGB("rgb", COLOR, INT, INT, INT),
    NEW_TURTLE("new_turtle", TURTLE, FLOAT, FLOAT);

    private final String nome;
    private final Tipo retorno;
    private final List<Tipo> parametros;

    Embutida(String nome, Tipo retorno, Tipo... parametros) {
        this.nome = nome;
        this.retorno = retorno;
        this.parametros = List.of(parametros);
    }

    public String nome() {
        return nome;
    }

    public List<Tipo> parametros() {
        return parametros;
    }

    /**
     * Tipo do resultado para argumentos dos tipos informados. Só {@code random}
     * depende deles: devolve {@code int} quando os dois são {@code int}.
     * Não confere quantidade nem compatibilidade, o que cabe à análise semântica.
     */
    public Tipo retornoPara(List<Tipo> argumentos) {
        if (this == RANDOM && argumentos.stream().allMatch(tipo -> tipo == INT)) {
            return INT;
        }
        return retorno;
    }

    public static Optional<Embutida> porNome(String nome) {
        return Arrays.stream(values()).filter(funcao -> funcao.nome.equals(nome)).findFirst();
    }
}
