package br.turtledsl.backend;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Arredondamento decimal usado pela execução da linguagem. */
public final class Arredondamento {

    private Arredondamento() {
    }

    /** Infinito e NaN passam inalterados, para o interpretador relatar o erro com a posição. */
    public static double arredondar(double valor) {
        if (!Double.isFinite(valor)) {
            return valor;
        }
        return BigDecimal.valueOf(valor).setScale(5, RoundingMode.HALF_UP).doubleValue();
    }
}
