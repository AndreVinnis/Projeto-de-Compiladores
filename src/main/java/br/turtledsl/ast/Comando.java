package br.turtledsl.ast;

import br.turtledsl.lang.Tipo;
import java.util.List;
import java.util.Optional;

/**
 * Comandos da linguagem. A hierarquia é selada, então um {@code switch} sobre
 * {@code Comando} sem {@code default} só compila se tratar todos os casos.
 *
 * <p>A {@code posicao} de um comando é a do seu primeiro token. Nos comandos com
 * prefixo ({@code a.forward 50;}), é a do prefixo.
 */
public sealed interface Comando extends No {

    /**
     * Procedimento ({@code retorno} vazio) ou função. O parser garante que só
     * aparece no nível mais externo do programa.
     */
    record Definicao(Posicao posicao, Optional<Tipo> retorno, String nome,
                     List<Parametro> parametros, Bloco corpo) implements Comando {
        public Definicao {
            parametros = List.copyOf(parametros);
        }
    }

    /** {@code tipo nome = valor;} */
    record Declaracao(Posicao posicao, Tipo tipo, String nome, Expressao valor) implements Comando {
    }

    /** {@code nome = valor;} */
    record Atribuicao(Posicao posicao, String nome, Expressao valor) implements Comando {
    }

    /** Chamada usada como comando. O valor retornado, se houver, é descartado. */
    record ChamadaComando(Posicao posicao, Expressao.Chamada chamada) implements Comando {
    }

    /** {@code return;} ou {@code return valor;} */
    record Retorno(Posicao posicao, Optional<Expressao> valor) implements Comando {
    }

    /** {@code if (condicao) entao [else senao]} */
    record Se(Posicao posicao, Expressao condicao, Bloco entao, Optional<Bloco> senao)
            implements Comando {
    }

    /** {@code while (condicao) corpo} */
    record Enquanto(Posicao posicao, Expressao condicao, Bloco corpo) implements Comando {
    }

    /** {@code repeat vezes corpo} */
    record Repita(Posicao posicao, Expressao vezes, Bloco corpo) implements Comando {
    }

    /** {@code for variavel in inicio..fim corpo}, com as duas pontas incluídas. */
    record Para(Posicao posicao, String variavel, Expressao inicio, Expressao fim, Bloco corpo)
            implements Comando {
    }

    /** {@code { ... }}, que cria um escopo novo. */
    record Bloco(Posicao posicao, List<Comando> comandos) implements Comando {
        public Bloco {
            comandos = List.copyOf(comandos);
        }
    }

    /** {@code fill cor corpo} */
    record Preenchimento(Posicao posicao, Expressao cor, Bloco corpo) implements Comando {
    }

    /** Comandos do domínio, que atuam sobre uma tartaruga. */
    sealed interface ComandoTartaruga extends Comando {

        /** Variável usada como prefixo. Vazio indica a tartaruga padrão. */
        Optional<Expressao.Variavel> alvo();
    }

    enum Sentido {
        FRENTE, TRAS
    }

    /** {@code forward distancia;} ou {@code back distancia;} */
    record Mover(Posicao posicao, Optional<Expressao.Variavel> alvo, Sentido sentido,
                 Expressao distancia) implements ComandoTartaruga {
    }

    /** {@code turn graus;} */
    record Girar(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao graus)
            implements ComandoTartaruga {
    }

    /** {@code pen up;} ({@code abaixada} falso) ou {@code pen down;} */
    record Caneta(Posicao posicao, Optional<Expressao.Variavel> alvo, boolean abaixada)
            implements ComandoTartaruga {
    }

    /** {@code color cor;} */
    record MudarCor(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao cor)
            implements ComandoTartaruga {
    }

    /** {@code width espessura;} */
    record MudarEspessura(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao espessura)
            implements ComandoTartaruga {
    }

    /** {@code goto x, y;} */
    record IrPara(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao x, Expressao y)
            implements ComandoTartaruga {
    }
}
