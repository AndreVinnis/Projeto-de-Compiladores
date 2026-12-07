package br.turtledsl.errors;

import br.turtledsl.ast.Posicao;

/** Um erro no programa do usuário. */
public record Erro(Fase fase, Posicao posicao, String mensagem) {

    /** Formato documentado no README. */
    @Override
    public String toString() {
        return "Erro %s [linha %d, coluna %d]: %s"
                .formatted(fase.rotulo(), posicao.linha(), posicao.coluna(), mensagem);
    }
}
