package br.turtledsl.lang;

/** Tipos da TurtleDSL. */
public enum Tipo {
    INT("int"),
    FLOAT("float"),
    STRING("string"),
    BOOL("bool"),
    COLOR("color"),
    TURTLE("turtle");

    private final String nome;

    Tipo(String nome) {
        this.nome = nome;
    }

    /** Nome como se escreve no código-fonte. */
    public String nome() {
        return nome;
    }

    public boolean ehNumerico() {
        return this == INT || this == FLOAT;
    }
}
