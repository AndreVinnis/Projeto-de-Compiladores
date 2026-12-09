package br.turtledsl.semantic;

import static br.turtledsl.lang.Tipo.BOOL;
import static br.turtledsl.lang.Tipo.COLOR;
import static br.turtledsl.lang.Tipo.FLOAT;
import static br.turtledsl.lang.Tipo.INT;
import static br.turtledsl.lang.Tipo.STRING;
import static br.turtledsl.lang.Tipo.TURTLE;

import br.turtledsl.ast.Comando;
import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.Parametro;
import br.turtledsl.ast.Posicao;
import br.turtledsl.ast.Programa;
import br.turtledsl.errors.Erro;
import br.turtledsl.errors.Fase;
import br.turtledsl.lang.Cores;
import br.turtledsl.lang.Embutida;
import br.turtledsl.lang.Tipo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Percorre a AST uma vez, na ordem do código-fonte, e acumula os erros. Um uso só: cada análise
 * cria um verificador novo.
 *
 * <p>Os métodos de expressão devolvem o tipo, ou {@code null} quando ele não pôde ser determinado
 * porque um erro já foi relatado. Nesse caso as conferências que dependem dele são puladas, para
 * um erro não gerar uma cascata de outros.
 */
final class Verificador {

    private final List<Erro> erros = new ArrayList<>();
    private Escopo escopo = new Escopo(null);
    private Optional<Comando.Definicao> funcaoAtual = Optional.empty();

    List<Erro> verificar(Programa programa) {
        programa.comandos().forEach(this::comando);
        erros.sort(Comparator.comparingInt((Erro e) -> e.posicao().linha())
                .thenComparingInt(e -> e.posicao().coluna()));
        return List.copyOf(erros);
    }

    // ---------- comandos ----------

    private void comando(Comando comando) {
        switch (comando) {
            case Comando.Definicao d -> definicao(d);
            case Comando.Declaracao d -> declaracao(d);
            case Comando.Atribuicao a -> atribuicao(a);
            case Comando.ChamadaComando c -> chamada(c.chamada(), false);
            case Comando.Retorno r -> retorno(r);
            case Comando.Se s -> {
                condicao(s.condicao(), "if");
                bloco(s.entao());
                s.senao().ifPresent(this::bloco);
            }
            case Comando.Enquanto e -> {
                condicao(e.condicao(), "while");
                bloco(e.corpo());
            }
            case Comando.Repita r -> {
                exigir(INT, r.vezes(), "na quantidade do repeat");
                bloco(r.corpo());
            }
            case Comando.Para p -> para(p);
            case Comando.Bloco b -> bloco(b);
            case Comando.Preenchimento f -> {
                exigir(COLOR, f.cor(), "na cor do fill");
                bloco(f.corpo());
            }
            case Comando.Mover m -> {
                alvo(m);
                exigir(FLOAT, m.distancia(),
                        m.sentido() == Comando.Sentido.FRENTE ? "no forward" : "no back");
            }
            case Comando.Girar g -> {
                alvo(g);
                exigir(FLOAT, g.graus(), "no turn");
            }
            case Comando.Caneta c -> alvo(c);
            case Comando.MudarCor c -> {
                alvo(c);
                exigir(COLOR, c.cor(), "no color");
            }
            case Comando.MudarEspessura w -> {
                alvo(w);
                exigir(FLOAT, w.espessura(), "no width");
            }
            case Comando.IrPara g -> {
                alvo(g);
                exigir(FLOAT, g.x(), "na coordenada x do goto");
                exigir(FLOAT, g.y(), "na coordenada y do goto");
            }
        }
    }

    /** A gramática só admite {@code def} no nível mais externo, mas o tratamento não depende disso. */
    private void definicao(Comando.Definicao definicao) {
        List<Tipo> tipos = definicao.parametros().stream().map(Parametro::tipo).toList();
        // Declarada antes do corpo, para que a recursão direta enxergue o próprio nome.
        declarar(definicao.nome(), new Simbolo.Funcao(definicao.retorno(), tipos),
                definicao.posicao());

        Optional<Comando.Definicao> externa = funcaoAtual;
        funcaoAtual = Optional.of(definicao);
        emNovoEscopo(() -> {
            // Parâmetros e corpo compartilham o escopo.
            for (Parametro parametro : definicao.parametros()) {
                declarar(parametro.nome(), new Simbolo.Variavel(parametro.tipo()),
                        parametro.posicao());
            }
            definicao.corpo().comandos().forEach(this::comando);
        });
        funcaoAtual = externa;

        if (definicao.retorno().isPresent() && !terminaSempre(definicao.corpo())) {
            erro(definicao.posicao(), "a função '%s' pode terminar sem return em algum caminho"
                    .formatted(definicao.nome()));
        }
    }

    private void declaracao(Comando.Declaracao declaracao) {
        // O valor é verificado antes de o nome existir: "int x = x;" não enxerga o próprio x.
        exigir(declaracao.tipo(), declaracao.valor(),
                "na declaração de '%s'".formatted(declaracao.nome()));
        declarar(declaracao.nome(), new Simbolo.Variavel(declaracao.tipo()), declaracao.posicao());
    }

    private void atribuicao(Comando.Atribuicao atribuicao) {
        Tipo destino = tipoDaVariavel(atribuicao.nome(), atribuicao.posicao());
        Tipo valor = tipo(atribuicao.valor());
        if (destino != null) {
            conferir(destino, atribuicao.valor(), valor,
                    "na atribuição a '%s'".formatted(atribuicao.nome()));
        }
    }

    private void retorno(Comando.Retorno retorno) {
        if (funcaoAtual.isEmpty()) {
            retorno.valor().ifPresent(this::tipo);
            erro(retorno.posicao(), "return fora de função ou procedimento");
            return;
        }
        Comando.Definicao funcao = funcaoAtual.get();
        if (funcao.retorno().isEmpty()) {
            retorno.valor().ifPresent(valor -> {
                tipo(valor);
                erro(retorno.posicao(), "o procedimento '%s' não pode devolver valor"
                        .formatted(funcao.nome()));
            });
        } else if (retorno.valor().isEmpty()) {
            erro(retorno.posicao(), "a função '%s' deve devolver um valor do tipo %s"
                    .formatted(funcao.nome(), funcao.retorno().get().nome()));
        } else {
            exigir(funcao.retorno().get(), retorno.valor().get(), "no return");
        }
    }

    private void para(Comando.Para para) {
        exigir(INT, para.inicio(), "no início do for");
        exigir(INT, para.fim(), "no fim do for");
        emNovoEscopo(() -> {
            // A variável de controle pertence ao escopo do corpo.
            declarar(para.variavel(), new Simbolo.Variavel(INT), para.posicao());
            para.corpo().comandos().forEach(this::comando);
        });
    }

    private void bloco(Comando.Bloco bloco) {
        emNovoEscopo(() -> bloco.comandos().forEach(this::comando));
    }

    /** O prefixo de um comando do domínio precisa ser uma variável {@code turtle}. */
    private void alvo(Comando.ComandoTartaruga comando) {
        comando.alvo().ifPresent(prefixo -> {
            Tipo tipo = tipo(prefixo);
            if (tipo != null && tipo != TURTLE) {
                erro(prefixo.posicao(), "o prefixo '%s' deve ser turtle, mas é %s"
                        .formatted(prefixo.nome(), tipo.nome()));
            }
        });
    }

    /** Confere, no fim, que todo caminho da função termina em {@code return}. Laços não contam. */
    private boolean terminaSempre(Comando comando) {
        if (comando instanceof Comando.Retorno) {
            return true;
        }
        if (comando instanceof Comando.Bloco bloco) {
            return bloco.comandos().stream().anyMatch(this::terminaSempre);
        }
        if (comando instanceof Comando.Se se) {
            return se.senao().isPresent() && terminaSempre(se.entao())
                    && terminaSempre(se.senao().get());
        }
        if (comando instanceof Comando.Preenchimento preenchimento) {
            return terminaSempre(preenchimento.corpo());
        }
        return false;
    }

    // ---------- expressões ----------

    private Tipo tipo(Expressao expressao) {
        return switch (expressao) {
            case Expressao.LiteralInt l -> INT;
            case Expressao.LiteralFloat l -> FLOAT;
            case Expressao.LiteralString l -> STRING;
            case Expressao.LiteralBool l -> BOOL;
            case Expressao.Variavel v -> tipoDaVariavel(v.nome(), v.posicao());
            case Expressao.Chamada c -> chamada(c, true);
            case Expressao.Unaria u -> unaria(u);
            case Expressao.Binaria b -> binaria(b);
        };
    }

    private Tipo tipoDaVariavel(String nome, Posicao posicao) {
        Optional<Simbolo> simbolo = escopo.buscar(nome);
        if (simbolo.isPresent() && simbolo.get() instanceof Simbolo.Variavel variavel) {
            return variavel.tipo();
        }
        if (simbolo.isPresent() || Embutida.porNome(nome).isPresent()) {
            erro(posicao, "'%s' é uma função, não uma variável".formatted(nome));
        } else {
            erro(posicao, "variável '%s' não declarada".formatted(nome));
        }
        return null;
    }

    private Tipo unaria(Expressao.Unaria unaria) {
        Tipo operando = tipo(unaria.operando());
        boolean negacao = unaria.operador() == Expressao.OperadorUnario.NEGACAO;
        if (operando == null) {
            return negacao ? null : BOOL;
        }
        if (negacao ? operando.ehNumerico() : operando == BOOL) {
            return operando;
        }
        erro(unaria.posicao(), "o operador '%s' não se aplica a %s"
                .formatted(unaria.operador().simbolo(), operando.nome()));
        return negacao ? null : BOOL;
    }

    private Tipo binaria(Expressao.Binaria binaria) {
        Tipo esquerda = tipo(binaria.esquerda());
        Tipo direita = tipo(binaria.direita());
        var operador = binaria.operador();
        if (esquerda == null || direita == null) {
            return resultadoComErro(operador);
        }

        Tipo resultado = switch (operador) {
            case OU, E -> esquerda == BOOL && direita == BOOL ? BOOL : null;
            case IGUAL, DIFERENTE -> comparaveis(esquerda, direita) ? BOOL : null;
            case MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL ->
                    esquerda.ehNumerico() && direita.ehNumerico() ? BOOL : null;
            case SOMA -> esquerda == STRING && direita == STRING
                    ? STRING : aritmetico(esquerda, direita);
            case SUBTRACAO, MULTIPLICACAO, DIVISAO, RESTO -> aritmetico(esquerda, direita);
        };
        if (resultado == null) {
            erro(binaria.posicao(), "o operador '%s' não se aplica a %s e %s"
                    .formatted(operador.simbolo(), esquerda.nome(), direita.nome()));
            return resultadoComErro(operador);
        }
        return resultado;
    }

    /** {@code int} com {@code int} dá {@code int}, e qualquer mistura numérica dá {@code float}. */
    private static Tipo aritmetico(Tipo esquerda, Tipo direita) {
        if (!esquerda.ehNumerico() || !direita.ehNumerico()) {
            return null;
        }
        return esquerda == INT && direita == INT ? INT : FLOAT;
    }

    /** Números entre si, ou dois valores do mesmo tipo (menos {@code turtle}). */
    private static boolean comparaveis(Tipo esquerda, Tipo direita) {
        if (esquerda.ehNumerico() && direita.ehNumerico()) {
            return true;
        }
        return esquerda == direita && esquerda != TURTLE;
    }

    /** Tipo assumido quando o operador falha: o que ele produziria, se for sempre o mesmo. */
    private static Tipo resultadoComErro(Expressao.OperadorBinario operador) {
        return switch (operador) {
            case OU, E, IGUAL, DIFERENTE, MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL -> BOOL;
            case SOMA, SUBTRACAO, MULTIPLICACAO, DIVISAO, RESTO -> null;
        };
    }

    /**
     * Confere uma chamada, de função ou procedimento, embutido ou do usuário.
     *
     * @param comoValor {@code true} se o resultado é usado, o que um procedimento não permite
     * @return o tipo do resultado, ou {@code null} se não há valor ou ele é desconhecido
     */
    private Tipo chamada(Expressao.Chamada chamada, boolean comoValor) {
        List<Tipo> tipos = chamada.argumentos().stream().map(this::tipo).toList();

        Optional<Embutida> embutida = Embutida.porNome(chamada.nome());
        if (embutida.isPresent()) {
            conferirArgumentos(chamada, embutida.get().parametros(), tipos);
            if (tipos.contains(null)) {
                // Só o random depende do tipo dos argumentos.
                return embutida.get() == Embutida.RANDOM
                        ? null : embutida.get().retornoPara(List.of());
            }
            return embutida.get().retornoPara(tipos);
        }

        Optional<Simbolo> simbolo = escopo.buscar(chamada.nome());
        if (simbolo.isEmpty()) {
            erro(chamada.posicao(), "função '%s' não declarada".formatted(chamada.nome()));
            return null;
        }
        if (!(simbolo.get() instanceof Simbolo.Funcao funcao)) {
            erro(chamada.posicao(), "'%s' é uma variável, não uma função".formatted(chamada.nome()));
            return null;
        }
        conferirArgumentos(chamada, funcao.parametros(), tipos);
        if (funcao.retorno().isEmpty() && comoValor) {
            erro(chamada.posicao(), "o procedimento '%s' não devolve valor".formatted(chamada.nome()));
        }
        return funcao.retorno().orElse(null);
    }

    private void conferirArgumentos(Expressao.Chamada chamada, List<Tipo> parametros,
                                    List<Tipo> tipos) {
        if (parametros.size() != tipos.size()) {
            erro(chamada.posicao(), "'%s' espera %s, mas recebeu %d".formatted(
                    chamada.nome(), quantidade(parametros.size()), tipos.size()));
            return;
        }
        for (int i = 0; i < parametros.size(); i++) {
            conferir(parametros.get(i), chamada.argumentos().get(i), tipos.get(i),
                    "no argumento %d de '%s'".formatted(i + 1, chamada.nome()));
        }
    }

    private static String quantidade(int n) {
        return n == 1 ? "1 argumento" : n + " argumentos";
    }

    // ---------- compatibilidade ----------

    private void condicao(Expressao condicao, String estrutura) {
        exigir(BOOL, condicao, "na condição do " + estrutura);
    }

    private void exigir(Tipo esperado, Expressao expressao, String contexto) {
        conferir(esperado, expressao, tipo(expressao), contexto);
    }

    /**
     * Confere se {@code real}, o tipo já calculado de {@code expressao}, serve onde se espera
     * {@code esperado}. {@code contexto} completa a frase "tipo incompatível ...", como em "na declaração de 'x'".
     */
    private void conferir(Tipo esperado, Expressao expressao, Tipo real, String contexto) {
        if (esperado == COLOR && expressao instanceof Expressao.LiteralString literal) {
            if (Cores.deTexto(literal.valor()).isEmpty()) {
                erro(literal.posicao(), "cor inválida \"%s\"".formatted(literal.valor()));
            }
            return;
        }
        boolean serve = real == null || real == esperado || (esperado == FLOAT && real == INT);
        if (!serve) {
            erro(expressao.posicao(), "tipo incompatível %s: esperado %s, encontrado %s"
                    .formatted(contexto, esperado.nome(), real.nome()));
        }
    }

    // ---------- escopo e erros ----------

    private void declarar(String nome, Simbolo simbolo, Posicao posicao) {
        if (Embutida.porNome(nome).isPresent()) {
            erro(posicao, "'%s' é uma função embutida e não pode ser redeclarada".formatted(nome));
        } else if (!escopo.declarar(nome, simbolo)) {
            erro(posicao, "'%s' já foi declarado neste escopo".formatted(nome));
        }
    }

    private void emNovoEscopo(Runnable acao) {
        Escopo externo = escopo;
        escopo = new Escopo(externo);
        try {
            acao.run();
        } finally {
            escopo = externo;
        }
    }

    private void erro(Posicao posicao, String mensagem) {
        erros.add(new Erro(Fase.SEMANTICA, posicao, mensagem));
    }
}
