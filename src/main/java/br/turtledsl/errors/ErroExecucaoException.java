package br.turtledsl.errors;

import br.turtledsl.ast.Posicao;

/** Interrompe a interpretação. As demais fases acumulam {@link Erro} em lista. */
public class ErroExecucaoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient Erro erro;

    public ErroExecucaoException(Posicao posicao, String mensagem) {
        super(mensagem);
        this.erro = new Erro(Fase.EXECUCAO, posicao, mensagem);
    }

    public Erro erro() {
        return erro;
    }
}
