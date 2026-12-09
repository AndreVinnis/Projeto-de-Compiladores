package br.turtledsl.ast;

import br.turtledsl.lang.Tipo;
import java.util.List;
import java.util.Optional;

/** Comandos da linguagem. A {@code posicao} é a do primeiro token (nos comandos com prefixo, a do prefixo). */
public sealed interface Comando extends No {

    /** Procedimento ({@code retorno} vazio) ou função. */
    record Definicao(Posicao posicao, Optional<Tipo> retorno, String nome,
                     List<Parametro> parametros, Bloco corpo) implements Comando {
        public Definicao {
            parametros = List.copyOf(parametros);
        }
    }

    record Declaracao(Posicao posicao, Tipo tipo, String nome, Expressao valor) implements Comando {
    }

    record Atribuicao(Posicao posicao, String nome, Expressao valor) implements Comando {
    }

    /** Chamada usada como comando. O valor retornado, se houver, é descartado. */
    record ChamadaComando(Posicao posicao, Expressao.Chamada chamada) implements Comando {
    }

    record Retorno(Posicao posicao, Optional<Expressao> valor) implements Comando {
    }

    record Se(Posicao posicao, Expressao condicao, Bloco entao, Optional<Bloco> senao)
            implements Comando {
    }

    record Enquanto(Posicao posicao, Expressao condicao, Bloco corpo) implements Comando {
    }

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

    record Mover(Posicao posicao, Optional<Expressao.Variavel> alvo, Sentido sentido,
                 Expressao distancia) implements ComandoTartaruga {
    }

    record Girar(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao graus)
            implements ComandoTartaruga {
    }

    record Caneta(Posicao posicao, Optional<Expressao.Variavel> alvo, boolean abaixada)
            implements ComandoTartaruga {
    }

    record MudarCor(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao cor)
            implements ComandoTartaruga {
    }

    record MudarEspessura(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao espessura)
            implements ComandoTartaruga {
    }

    record IrPara(Posicao posicao, Optional<Expressao.Variavel> alvo, Expressao x, Expressao y)
            implements ComandoTartaruga {
    }
}
