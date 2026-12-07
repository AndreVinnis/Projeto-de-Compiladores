package br.turtledsl.errors;

/** Fase em que um erro foi detectado. */
public enum Fase {
    LEXICA("léxico"),
    SINTATICA("sintático"),
    SEMANTICA("semântico"),
    EXECUCAO("de execução");

    private final String rotulo;

    Fase(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Complemento da palavra "Erro" nas mensagens. */
    public String rotulo() {
        return rotulo;
    }
}
