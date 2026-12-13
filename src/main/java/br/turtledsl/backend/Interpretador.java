package br.turtledsl.backend;

import br.turtledsl.ast.Comando;
import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.Parametro;
import br.turtledsl.ast.Posicao;
import br.turtledsl.ast.Programa;
import br.turtledsl.errors.ErroExecucaoException;
import br.turtledsl.lang.Cores;
import br.turtledsl.lang.Embutida;
import br.turtledsl.lang.Tipo;
import java.awt.Color;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/** Ponto de entrada do backend. */
public class Interpretador {

    private static final int LIMITE_RECURSAO = 2000;
    private static final long PILHA_INTERPRETADOR = 512L * 1024 * 1024;

    private final Random aleatorio;
    private List<Desenho.Elemento> elementos;
    private Tartaruga padrao;
    private Ambiente ambiente;
    private Map<String, DefinicaoRuntime> funcoes;
    private Deque<DefinicaoRuntime> chamadas;
    private List<PreenchimentoAtivo> preenchimentos;
    private int profundidade;

    private record DefinicaoRuntime(Comando.Definicao definicao,
                                    Set<String> globaisVisiveis,
                                    Set<String> funcoesVisiveis) {
    }

    private record Fluxo(boolean retornou, Object valor) {
        private static final Fluxo CONTINUA = new Fluxo(false, null);
    }

    private record PreenchimentoAtivo(int indice, List<Desenho.Ponto> vertices, Color cor) {
    }

    public Interpretador() {
        this(new Random());
    }

    public Interpretador(Random aleatorio) {
        this.aleatorio = aleatorio;
        reiniciarEstado();
    }

    /** Interpreta um programa e devolve o desenho produzido em memória. */
    public Desenho interpretar(Programa programa) {
        reiniciarEstado();
        AtomicReference<Desenho> resultado = new AtomicReference<>();
        AtomicReference<Throwable> falha = new AtomicReference<>();
        Thread thread = new Thread(null, () -> {
            try {
                executarComandos(programa.comandos());
                resultado.set(new Desenho(elementos));
            } catch (RuntimeException | Error erro) {
                falha.set(erro);
            }
        }, "interpretador-turtledsl", PILHA_INTERPRETADOR);
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interpretação interrompida", erro);
        }
        Throwable erro = falha.get();
        if (erro instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (erro instanceof Error fatal) {
            throw fatal;
        }
        return resultado.get();
    }

    /**
     * Executa o programa e mostra o desenho. Pressupõe semântica sem erros. Com saída SVG, só grava
     * o arquivo; sem ela, abre a janela, exceto em ambiente sem interface gráfica.
     *
     * @throws UncheckedIOException se o SVG não puder ser gravado
     */
    public void executar(Programa programa, Optional<Path> saidaSvg) {
        Desenho desenho = interpretar(programa);
        if (saidaSvg.isPresent()) {
            try {
                ExportadorSvg.gravar(desenho, saidaSvg.get());
            } catch (IOException erro) {
                throw new UncheckedIOException(erro);
            }
        } else if (!GraphicsEnvironment.isHeadless()) {
            JanelaDesenho.abrir(desenho);
        }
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

    private void reiniciarEstado() {
        elementos = new ArrayList<>();
        padrao = new Tartaruga(elementos);
        ambiente = new Ambiente();
        funcoes = new HashMap<>();
        chamadas = new ArrayDeque<>();
        preenchimentos = new ArrayList<>();
        profundidade = 0;
    }

    private Fluxo executarComandos(List<Comando> comandos) {
        for (Comando comando : comandos) {
            Fluxo fluxo = executarComando(comando);
            if (fluxo.retornou()) {
                return fluxo;
            }
        }
        return Fluxo.CONTINUA;
    }

    private Fluxo executarComando(Comando comando) {
        return switch (comando) {
            case Comando.Definicao definicao -> {
                registrarDefinicao(definicao);
                yield Fluxo.CONTINUA;
            }
            case Comando.Declaracao declaracao -> {
                Object valor = coagir(avaliarExpressao(declaracao.valor()),
                        declaracao.tipo(), declaracao.valor());
                ambiente.declarar(declaracao.nome(), declaracao.tipo(),
                        valor, declaracao.posicao());
                yield Fluxo.CONTINUA;
            }
            case Comando.Atribuicao atribuicao -> {
                Ambiente.Variavel variavel =
                        ambiente.buscar(atribuicao.nome(), atribuicao.posicao());
                Object valor = coagir(avaliarExpressao(atribuicao.valor()),
                        variavel.tipo(), atribuicao.valor());
                ambiente.atribuir(atribuicao.nome(), valor, atribuicao.posicao());
                yield Fluxo.CONTINUA;
            }
            case Comando.ChamadaComando chamada -> {
                avaliarChamada(chamada.chamada());
                yield Fluxo.CONTINUA;
            }
            case Comando.Retorno retorno -> executarRetorno(retorno);
            case Comando.Se se -> executarSe(se);
            case Comando.Enquanto enquanto -> executarEnquanto(enquanto);
            case Comando.Repita repita -> executarRepita(repita);
            case Comando.Para para -> executarPara(para);
            case Comando.Bloco bloco -> executarBloco(bloco);
            case Comando.Preenchimento preenchimento -> executarPreenchimento(preenchimento);
            case Comando.Mover mover -> {
                Tartaruga tartaruga = alvo(mover);
                double distancia = ((Number) coagir(
                        avaliarExpressao(mover.distancia()), Tipo.FLOAT, mover.distancia()))
                        .doubleValue();
                if (mover.sentido() == Comando.Sentido.FRENTE) {
                    tartaruga.frente(distancia);
                } else {
                    tartaruga.tras(distancia);
                }
                exigirFinito(tartaruga.x(), mover.posicao());
                exigirFinito(tartaruga.y(), mover.posicao());
                registrarPontoPreenchimento(tartaruga);
                yield Fluxo.CONTINUA;
            }
            case Comando.Girar girar -> {
                double graus = ((Number) coagir(
                        avaliarExpressao(girar.graus()), Tipo.FLOAT, girar.graus()))
                        .doubleValue();
                alvo(girar).girar(graus);
                yield Fluxo.CONTINUA;
            }
            case Comando.Caneta caneta -> {
                Tartaruga tartaruga = alvo(caneta);
                if (caneta.abaixada()) {
                    tartaruga.abaixarCaneta();
                } else {
                    tartaruga.levantarCaneta();
                }
                yield Fluxo.CONTINUA;
            }
            case Comando.MudarCor mudarCor -> {
                Color cor = (Color) coagir(
                        avaliarExpressao(mudarCor.cor()), Tipo.COLOR, mudarCor.cor());
                alvo(mudarCor).mudarCor(cor);
                yield Fluxo.CONTINUA;
            }
            case Comando.MudarEspessura espessura -> {
                double valor = ((Number) coagir(
                        avaliarExpressao(espessura.espessura()),
                        Tipo.FLOAT, espessura.espessura())).doubleValue();
                if (valor <= 0) {
                    throw new ErroExecucaoException(espessura.posicao(),
                            "width deve ser maior que zero");
                }
                alvo(espessura).mudarEspessura(valor);
                yield Fluxo.CONTINUA;
            }
            case Comando.IrPara irPara -> {
                double x = ((Number) coagir(
                        avaliarExpressao(irPara.x()), Tipo.FLOAT, irPara.x())).doubleValue();
                double y = ((Number) coagir(
                        avaliarExpressao(irPara.y()), Tipo.FLOAT, irPara.y())).doubleValue();
                Tartaruga tartaruga = alvo(irPara);
                tartaruga.irPara(x, y);
                registrarPontoPreenchimento(tartaruga);
                yield Fluxo.CONTINUA;
            }
        };
    }

    private Fluxo executarRetorno(Comando.Retorno retorno) {
        if (chamadas.isEmpty()) {
            throw new ErroExecucaoException(retorno.posicao(), "return fora de função");
        }
        Object valor = retorno.valor().map(this::avaliarExpressao).orElse(null);
        if (valor != null) {
            Tipo tipo = chamadas.peek().definicao().retorno().orElseThrow();
            valor = coagir(valor, tipo, retorno.valor().orElseThrow());
        }
        return new Fluxo(true, valor);
    }

    private Fluxo executarSe(Comando.Se se) {
        boolean condicao = (Boolean) avaliarExpressao(se.condicao());
        if (condicao) {
            return executarBloco(se.entao());
        }
        return se.senao().map(this::executarBloco).orElse(Fluxo.CONTINUA);
    }

    private Fluxo executarEnquanto(Comando.Enquanto enquanto) {
        while ((Boolean) avaliarExpressao(enquanto.condicao())) {
            Fluxo fluxo = executarBloco(enquanto.corpo());
            if (fluxo.retornou()) {
                return fluxo;
            }
        }
        return Fluxo.CONTINUA;
    }

    private Fluxo executarRepita(Comando.Repita repita) {
        int vezes = (Integer) avaliarExpressao(repita.vezes());
        for (int i = 0; i < vezes; i++) {
            Fluxo fluxo = executarBloco(repita.corpo());
            if (fluxo.retornou()) {
                return fluxo;
            }
        }
        return Fluxo.CONTINUA;
    }

    private Fluxo executarPara(Comando.Para para) {
        int inicio = (Integer) avaliarExpressao(para.inicio());
        int fim = (Integer) avaliarExpressao(para.fim());
        // long evita que o contador dê a volta quando o fim é o maior int.
        for (long i = inicio; i <= fim; i++) {
            // Um escopo por volta, compartilhado entre a variável de controle e o corpo.
            ambiente.abrirEscopo();
            try {
                ambiente.declarar(para.variavel(), Tipo.INT, (int) i, para.posicao());
                Fluxo fluxo = executarComandos(para.corpo().comandos());
                if (fluxo.retornou()) {
                    return fluxo;
                }
            } finally {
                ambiente.fecharEscopo();
            }
        }
        return Fluxo.CONTINUA;
    }

    private Fluxo executarBloco(Comando.Bloco bloco) {
        ambiente.abrirEscopo();
        try {
            return executarComandos(bloco.comandos());
        } finally {
            ambiente.fecharEscopo();
        }
    }

    private Fluxo executarPreenchimento(Comando.Preenchimento preenchimento) {
        Color cor = (Color) coagir(
                avaliarExpressao(preenchimento.cor()), Tipo.COLOR, preenchimento.cor());
        List<Desenho.Ponto> vertices = new ArrayList<>();
        vertices.add(new Desenho.Ponto(padrao.x(), padrao.y()));
        int indice = elementos.size();
        elementos.add(null);
        PreenchimentoAtivo ativo = new PreenchimentoAtivo(indice, vertices, cor);
        preenchimentos.add(ativo);
        Fluxo fluxo;
        try {
            fluxo = executarBloco(preenchimento.corpo());
        } finally {
            preenchimentos.remove(preenchimentos.size() - 1);
            elementos.set(indice, new Desenho.Area(vertices, cor));
        }
        return fluxo;
    }

    private void registrarPontoPreenchimento(Tartaruga tartaruga) {
        if (tartaruga == padrao) {
            Desenho.Ponto ponto = new Desenho.Ponto(padrao.x(), padrao.y());
            preenchimentos.forEach(preenchimento -> preenchimento.vertices().add(ponto));
        }
    }

    private void registrarDefinicao(Comando.Definicao definicao) {
        Set<String> nomesFuncoes = new HashSet<>(funcoes.keySet());
        nomesFuncoes.add(definicao.nome());
        funcoes.put(definicao.nome(), new DefinicaoRuntime(
                definicao, ambiente.globais().keySet(), Set.copyOf(nomesFuncoes)));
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
        exigirFinito(resultado, binaria.posicao());
        return switch (operador) {
            case MULTIPLICACAO, DIVISAO, RESTO -> Arredondamento.arredondar(resultado);
            default -> resultado;
        };
    }

    private static void exigirFinito(double valor, Posicao posicao) {
        if (!Double.isFinite(valor)) {
            throw new ErroExecucaoException(posicao, "número grande demais para um float");
        }
    }

    private static boolean iguais(Object esquerda, Object direita) {
        if (esquerda instanceof Number a && direita instanceof Number b) {
            return a.doubleValue() == b.doubleValue();
        }
        return esquerda.equals(direita);
    }

    private static int comparar(Object esquerda, Object direita) {
        double a = ((Number) esquerda).doubleValue();
        double b = ((Number) direita).doubleValue();
        // Double.compare não serve aqui: ele considera -0.0 menor que 0.0.
        return a < b ? -1 : a > b ? 1 : 0;
    }

    private Object avaliarChamada(Expressao.Chamada chamada) {
        Optional<Embutida> embutida = Embutida.porNome(chamada.nome());
        if (embutida.isPresent()) {
            List<Object> argumentos = chamada.argumentos().stream()
                    .map(this::avaliarExpressao).toList();
            return avaliarEmbutida(chamada, embutida.get(), argumentos);
        }
        DefinicaoRuntime funcao = funcoes.get(chamada.nome());
        if (funcao == null || (!chamadas.isEmpty()
                && !chamadas.peek().funcoesVisiveis().contains(chamada.nome()))) {
            throw new ErroExecucaoException(chamada.posicao(),
                    "função '%s' não declarada".formatted(chamada.nome()));
        }
        List<Object> argumentos = chamada.argumentos().stream()
                .map(this::avaliarExpressao).toList();
        return executarFuncao(funcao, chamada, argumentos);
    }

    private Object executarFuncao(DefinicaoRuntime funcao, Expressao.Chamada chamada,
                                  List<Object> argumentos) {
        if (profundidade >= LIMITE_RECURSAO) {
            throw new ErroExecucaoException(chamada.posicao(),
                    "recursão excessiva (limite de %d chamadas)".formatted(LIMITE_RECURSAO));
        }
        List<Parametro> parametros = funcao.definicao().parametros();
        if (parametros.size() != argumentos.size()) {
            throw new ErroExecucaoException(chamada.posicao(),
                    "número incorreto de argumentos para '%s'".formatted(chamada.nome()));
        }
        List<Object> valores = new ArrayList<>();
        for (int i = 0; i < parametros.size(); i++) {
            valores.add(coagir(argumentos.get(i), parametros.get(i).tipo(),
                    chamada.argumentos().get(i)));
        }

        profundidade++;
        ambiente.abrirChamada(funcao.globaisVisiveis());
        chamadas.push(funcao);
        try {
            for (int i = 0; i < parametros.size(); i++) {
                Parametro parametro = parametros.get(i);
                ambiente.declarar(parametro.nome(), parametro.tipo(), valores.get(i),
                        parametro.posicao());
            }
            Fluxo fluxo = executarComandos(funcao.definicao().corpo().comandos());
            return fluxo.valor();
        } finally {
            chamadas.pop();
            ambiente.fecharChamada();
            profundidade--;
        }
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
        double sorteado = a == b ? a : a + aleatorio.nextDouble() * (b - a);
        exigirFinito(sorteado, chamada.posicao());
        return sorteado;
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

    private Tartaruga alvo(Comando.ComandoTartaruga comando) {
        if (comando.alvo().isEmpty()) {
            return padrao;
        }
        Object valor = avaliarExpressao(comando.alvo().get());
        if (valor instanceof Tartaruga tartaruga) {
            return tartaruga;
        }
        throw new ErroExecucaoException(comando.alvo().get().posicao(),
                "o prefixo do comando não contém uma tartaruga");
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
