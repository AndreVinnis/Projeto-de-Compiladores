package br.turtledsl.backend;

import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.Posicao;
import br.turtledsl.ast.Programa;
import br.turtledsl.errors.ErroExecucaoException;
import br.turtledsl.lang.Cores;
import br.turtledsl.lang.Embutida;
import br.turtledsl.lang.Tipo;
import java.awt.Color;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/** Ponto de entrada do backend. */
public class Interpretador {

    private final Random aleatorio;
    private final List<Desenho.Elemento> elementos = new ArrayList<>();
    private final Tartaruga padrao = new Tartaruga(elementos);
    private final Ambiente ambiente = new Ambiente();
    private final Map<String, DefinicaoRuntime> funcoes = new HashMap<>();

    private record DefinicaoRuntime(br.turtledsl.ast.Comando.Definicao definicao,
                                    java.util.Set<String> globaisVisiveis,
                                    java.util.Set<String> funcoesVisiveis) {
    }

    public Interpretador() {
        this(new Random());
    }

    public Interpretador(Random aleatorio) {
        this.aleatorio = aleatorio;
    }

    /** Executa o programa e mostra o desenho. Pressupõe semântica sem erros. */
    public void executar(Programa programa, Optional<Path> saidaSvg) {
        throw new UnsupportedOperationException("Interpretador ainda não implementado");
    }

    Object avaliarExpressao(Expressao expressao) {
        return switch (expressao) {
            case Expressao.LiteralInt literal -> literal.valor();
            case Expressao.LiteralFloat literal -> literal.valor();
            case Expressao.LiteralString literal -> literal.valor();
            case Expressao.LiteralBool literal -> literal.valor();
            case Expressao.Variavel variavel ->
                    ambiente.buscar(variavel.nome(), variavel.posicao()).valor();
            case Expressao.Chamada chamada -> avaliarChamada(chamada);
            case Expressao.Unaria unaria -> avaliarUnaria(unaria);
            case Expressao.Binaria binaria -> avaliarBinaria(binaria);
        };
    }

    private Object avaliarUnaria(Expressao.Unaria unaria) {
        Object operando = avaliarExpressao(unaria.operando());
        return switch (unaria.operador()) {
            case NEGACAO -> operando instanceof Integer inteiro
                    ? -inteiro : -((Number) operando).doubleValue();
            case NAO -> !((Boolean) operando);
        };
    }

    private Object avaliarBinaria(Expressao.Binaria binaria) {
        Object esquerda = avaliarExpressao(binaria.esquerda());
        if (binaria.operador() == Expressao.OperadorBinario.E && !((Boolean) esquerda)) {
            return false;
        }
        if (binaria.operador() == Expressao.OperadorBinario.OU && ((Boolean) esquerda)) {
            return true;
        }
        Object direita = avaliarExpressao(binaria.direita());
        var operador = binaria.operador();
        return switch (operador) {
            case OU -> (Boolean) esquerda || (Boolean) direita;
            case E -> (Boolean) esquerda && (Boolean) direita;
            case IGUAL -> iguais(esquerda, direita);
            case DIFERENTE -> !iguais(esquerda, direita);
            case MENOR -> comparar(esquerda, direita) < 0;
            case MENOR_IGUAL -> comparar(esquerda, direita) <= 0;
            case MAIOR -> comparar(esquerda, direita) > 0;
            case MAIOR_IGUAL -> comparar(esquerda, direita) >= 0;
            case SOMA -> esquerda instanceof String texto
                    ? texto + (String) direita : aritmetica(binaria, esquerda, direita);
            case SUBTRACAO, MULTIPLICACAO, DIVISAO, RESTO ->
                    aritmetica(binaria, esquerda, direita);
        };
    }

    private Object aritmetica(Expressao.Binaria binaria, Object esquerda, Object direita) {
        boolean inteiros = esquerda instanceof Integer && direita instanceof Integer;
        double a = ((Number) esquerda).doubleValue();
        double b = ((Number) direita).doubleValue();
        var operador = binaria.operador();
        if ((operador == Expressao.OperadorBinario.DIVISAO
                || operador == Expressao.OperadorBinario.RESTO) && b == 0) {
            throw new ErroExecucaoException(binaria.posicao(), "divisão por zero");
        }
        if (inteiros) {
            int x = (Integer) esquerda;
            int y = (Integer) direita;
            return switch (operador) {
                case SOMA -> x + y;
                case SUBTRACAO -> x - y;
                case MULTIPLICACAO -> x * y;
                case DIVISAO -> x / y;
                case RESTO -> x % y;
                default -> throw new IllegalStateException("operador aritmético inesperado");
            };
        }
        double resultado = switch (operador) {
            case SOMA -> a + b;
            case SUBTRACAO -> a - b;
            case MULTIPLICACAO -> a * b;
            case DIVISAO -> a / b;
            case RESTO -> a % b;
            default -> throw new IllegalStateException("operador aritmético inesperado");
        };
        return Arredondamento.arredondar(resultado);
    }

    private static boolean iguais(Object esquerda, Object direita) {
        if (esquerda instanceof Number a && direita instanceof Number b) {
            return Double.compare(a.doubleValue(), b.doubleValue()) == 0;
        }
        return esquerda.equals(direita);
    }

    private static int comparar(Object esquerda, Object direita) {
        return Double.compare(((Number) esquerda).doubleValue(), ((Number) direita).doubleValue());
    }

    private Object avaliarChamada(Expressao.Chamada chamada) {
        Optional<Embutida> embutida = Embutida.porNome(chamada.nome());
        if (embutida.isPresent()) {
            List<Object> argumentos = chamada.argumentos().stream()
                    .map(this::avaliarExpressao).toList();
            return avaliarEmbutida(chamada, embutida.get(), argumentos);
        }
        DefinicaoRuntime funcao = funcoes.get(chamada.nome());
        if (funcao == null) {
            throw new ErroExecucaoException(chamada.posicao(),
                    "função '%s' não declarada".formatted(chamada.nome()));
        }
        throw new UnsupportedOperationException("execução de funções será integrada com comandos");
    }

    private Object avaliarEmbutida(Expressao.Chamada chamada, Embutida embutida,
                                   List<Object> argumentos) {
        return switch (embutida) {
            case SIN -> Arredondamento.arredondar(
                    Math.sin(Math.toRadians(numero(argumentos, 0).doubleValue())));
            case COS -> Arredondamento.arredondar(
                    Math.cos(Math.toRadians(numero(argumentos, 0).doubleValue())));
            case SQRT -> {
                double valor = numero(argumentos, 0).doubleValue();
                if (valor < 0) {
                    throw new ErroExecucaoException(chamada.posicao(),
                            "raiz quadrada de número negativo");
                }
                yield Arredondamento.arredondar(Math.sqrt(valor));
            }
            case RANDOM -> aleatorio(chamada, argumentos);
            case POSX -> padrao.x();
            case POSY -> padrao.y();
            case HEADING -> padrao.direcao();
            case RGB -> corRgb(chamada, argumentos);
            case NEW_TURTLE -> new Tartaruga(elementos,
                    numero(argumentos, 0).doubleValue(),
                        numero(argumentos, 1).doubleValue());
        };
    }

    private Object aleatorio(Expressao.Chamada chamada, List<Object> argumentos) {
        Number inicio = numero(argumentos, 0);
        Number fim = numero(argumentos, 1);
        if (inicio.doubleValue() > fim.doubleValue()) {
            throw new ErroExecucaoException(chamada.posicao(),
                    "o primeiro argumento de random não pode ser maior que o segundo");
        }
        if (inicio instanceof Integer a && fim instanceof Integer b) {
            return Math.toIntExact(aleatorio.nextLong((long) b - a + 1) + a);
        }
        double a = inicio.doubleValue();
        double b = fim.doubleValue();
        return a == b ? a : a + aleatorio.nextDouble() * (b - a);
    }

    private static Color corRgb(Expressao.Chamada chamada, List<Object> argumentos) {
        int vermelho = (Integer) argumentos.get(0);
        int verde = (Integer) argumentos.get(1);
        int azul = (Integer) argumentos.get(2);
        if (vermelho < 0 || vermelho > 255 || verde < 0 || verde > 255
                || azul < 0 || azul > 255) {
            throw new ErroExecucaoException(chamada.posicao(),
                    "componentes de rgb devem estar entre 0 e 255");
        }
        return new Color(vermelho, verde, azul);
    }

    private static Number numero(List<Object> argumentos, int indice) {
        return (Number) argumentos.get(indice);
    }

    Object coagir(Object valor, Tipo alvo, Expressao expressao) {
        if (alvo == Tipo.FLOAT && valor instanceof Integer inteiro) {
            return inteiro.doubleValue();
        }
        if (alvo == Tipo.COLOR && expressao instanceof Expressao.LiteralString literal) {
            return Cores.deTexto(literal.valor()).orElseThrow(() ->
                    new ErroExecucaoException(literal.posicao(),
                            "cor inválida \"%s\"".formatted(literal.valor())));
        }
        return valor;
    }
}
