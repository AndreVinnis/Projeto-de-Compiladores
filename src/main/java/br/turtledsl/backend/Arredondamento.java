package br.turtledsl.backend;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Arredondamento decimal usado pela execução da linguagem. */
public final class Arredondamento {

    private Arredondamento() {
    }

    public static double arredondar(double valor) {
        return BigDecimal.valueOf(valor).setScale(5, RoundingMode.HALF_UP).doubleValue();
    }
}
