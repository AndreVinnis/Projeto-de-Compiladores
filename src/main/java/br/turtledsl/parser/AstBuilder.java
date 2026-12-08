package br.turtledsl.parser;

import br.turtledsl.ast.Comando;
import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.No;
import br.turtledsl.ast.Parametro;
import br.turtledsl.ast.Posicao;
import br.turtledsl.ast.Programa;
import br.turtledsl.lang.Tipo;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.antlr.v4.runtime.Token;

/**
 * Converte a parse tree do ANTLR na AST. Pressupõe uma árvore sem erros léxicos nem
 * sintáticos, porque a recuperação de erros do ANTLR deixa nós incompletos.
 */
final class AstBuilder extends TurtleDSLBaseVisitor<No> {

    Programa construir(TurtleDSLParser.ProgramaContext contexto) {
        return new Programa(contexto.item().stream()
                .map(item -> item.definicao() != null
                        ? definicao(item.definicao())
                        : comando(item.comando()))
                .toList());
    }

    // ------------------------------------------------------------ estrutura

    private Comando definicao(TurtleDSLParser.DefinicaoContext contexto) {
        List<Parametro> parametros = contexto.parametros() == null
                ? List.of()
                : contexto.parametros().parametro().stream()
                        .map(p -> new Parametro(posicao(p.getStart()), tipo(p.tipo()),
                                p.IDENT().getText()))
                        .toList();
        return new Comando.Definicao(
                posicao(contexto.getStart()),
                Optional.ofNullable(contexto.tipo()).map(AstBuilder::tipo),
                contexto.IDENT().getText(),
                parametros,
                bloco(contexto.bloco()));
    }

    private static Tipo tipo(TurtleDSLParser.TipoContext contexto) {
        return porTexto(Tipo.values(), Tipo::nome, contexto.getText());
    }

    private Comando.Bloco bloco(TurtleDSLParser.BlocoContext contexto) {
        return new Comando.Bloco(posicao(contexto.getStart()),
                contexto.comando().stream().map(this::comando).toList());
    }

    // ------------------------------------------------------------ comandos

    private Comando comando(TurtleDSLParser.ComandoContext contexto) {
        return (Comando) visit(contexto);
    }

    @Override
    public No visitDeclaracao(TurtleDSLParser.DeclaracaoContext contexto) {
        return new Comando.Declaracao(posicao(contexto.getStart()), tipo(contexto.tipo()),
                contexto.IDENT().getText(), expressao(contexto.expressao()));
    }

    @Override
    public No visitAtribuicao(TurtleDSLParser.AtribuicaoContext contexto) {
        return new Comando.Atribuicao(posicao(contexto.getStart()),
                contexto.IDENT().getText(), expressao(contexto.expressao()));
    }

    @Override
    public No visitChamadaComando(TurtleDSLParser.ChamadaComandoContext contexto) {
        return new Comando.ChamadaComando(posicao(contexto.getStart()),
                chamada(contexto.chamada()));
    }

    @Override
    public No visitSe(TurtleDSLParser.SeContext contexto) {
        return new Comando.Se(posicao(contexto.getStart()), expressao(contexto.expressao()),
                bloco(contexto.bloco(0)),
                Optional.ofNullable(contexto.bloco(1)).map(this::bloco));
    }

    @Override
    public No visitEnquanto(TurtleDSLParser.EnquantoContext contexto) {
        return new Comando.Enquanto(posicao(contexto.getStart()),
                expressao(contexto.expressao()), bloco(contexto.bloco()));
    }

    @Override
    public No visitRepita(TurtleDSLParser.RepitaContext contexto) {
        return new Comando.Repita(posicao(contexto.getStart()),
                expressao(contexto.expressao()), bloco(contexto.bloco()));
    }

    @Override
    public No visitPara(TurtleDSLParser.ParaContext contexto) {
        return new Comando.Para(posicao(contexto.getStart()), contexto.IDENT().getText(),
                expressao(contexto.expressao(0)), expressao(contexto.expressao(1)),
                bloco(contexto.bloco()));
    }

    @Override
    public No visitRetorno(TurtleDSLParser.RetornoContext contexto) {
        return new Comando.Retorno(posicao(contexto.getStart()),
                Optional.ofNullable(contexto.expressao()).map(this::expressao));
    }

    @Override
    public No visitPreenchimento(TurtleDSLParser.PreenchimentoContext contexto) {
        return new Comando.Preenchimento(posicao(contexto.getStart()),
                expressao(contexto.expressao()), bloco(contexto.bloco()));
    }

    @Override
    public No visitBlocoComando(TurtleDSLParser.BlocoComandoContext contexto) {
        return bloco(contexto.bloco());
    }

    @Override
    public No visitComandoTartaruga(TurtleDSLParser.ComandoTartarugaContext contexto) {
        Posicao posicao = posicao(contexto.getStart());
        Optional<Expressao.Variavel> alvo = Optional.ofNullable(contexto.IDENT())
                .map(nome -> new Expressao.Variavel(posicao(nome.getSymbol()), nome.getText()));

        return switch (contexto.acao()) {
            case TurtleDSLParser.AvancarContext a -> new Comando.Mover(
                    posicao, alvo, Comando.Sentido.FRENTE, expressao(a.expressao()));
            case TurtleDSLParser.RecuarContext a -> new Comando.Mover(
                    posicao, alvo, Comando.Sentido.TRAS, expressao(a.expressao()));
            case TurtleDSLParser.GirarContext a ->
                    new Comando.Girar(posicao, alvo, expressao(a.expressao()));
            case TurtleDSLParser.CanetaContext a ->
                    new Comando.Caneta(posicao, alvo, a.estado.getText().equals("down"));
            case TurtleDSLParser.MudarCorContext a ->
                    new Comando.MudarCor(posicao, alvo, expressao(a.expressao()));
            case TurtleDSLParser.MudarEspessuraContext a ->
                    new Comando.MudarEspessura(posicao, alvo, expressao(a.expressao()));
            case TurtleDSLParser.IrParaContext a -> new Comando.IrPara(
                    posicao, alvo, expressao(a.expressao(0)), expressao(a.expressao(1)));
            default -> throw new IllegalStateException("ação desconhecida: " + contexto.getText());
        };
    }

    // ------------------------------------------------------------ expressões

    private Expressao expressao(TurtleDSLParser.ExpressaoContext contexto) {
        return (Expressao) visit(contexto);
    }

    @Override
    public No visitUnaria(TurtleDSLParser.UnariaContext contexto) {
        var operador = porTexto(Expressao.OperadorUnario.values(),
                Expressao.OperadorUnario::simbolo, contexto.operador.getText());
        return new Expressao.Unaria(posicao(contexto.getStart()), operador,
                expressao(contexto.expressao()));
    }

    /** A posição é a do operador, para o erro apontar para ele. */
    @Override
    public No visitBinaria(TurtleDSLParser.BinariaContext contexto) {
        var operador = porTexto(Expressao.OperadorBinario.values(),
                Expressao.OperadorBinario::simbolo, contexto.operador.getText());
        return new Expressao.Binaria(posicao(contexto.operador), operador,
                expressao(contexto.expressao(0)), expressao(contexto.expressao(1)));
    }

    @Override
    public No visitSimples(TurtleDSLParser.SimplesContext contexto) {
        return visit(contexto.primaria());
    }

    @Override
    public No visitLiteralInt(TurtleDSLParser.LiteralIntContext contexto) {
        // A análise léxica já rejeitou os números que não cabem em int.
        return new Expressao.LiteralInt(posicao(contexto.getStart()),
                Integer.parseInt(contexto.getText()));
    }

    @Override
    public No visitLiteralFloat(TurtleDSLParser.LiteralFloatContext contexto) {
        return new Expressao.LiteralFloat(posicao(contexto.getStart()),
                Double.parseDouble(contexto.getText()));
    }

    @Override
    public No visitLiteralString(TurtleDSLParser.LiteralStringContext contexto) {
        return new Expressao.LiteralString(posicao(contexto.getStart()),
                semAspasNemEscapes(contexto.getText()));
    }

    @Override
    public No visitLiteralBool(TurtleDSLParser.LiteralBoolContext contexto) {
        return new Expressao.LiteralBool(posicao(contexto.getStart()),
                contexto.valor.getText().equals("true"));
    }

    @Override
    public No visitChamadaExpressao(TurtleDSLParser.ChamadaExpressaoContext contexto) {
        return chamada(contexto.chamada());
    }

    @Override
    public No visitVariavel(TurtleDSLParser.VariavelContext contexto) {
        return new Expressao.Variavel(posicao(contexto.getStart()), contexto.getText());
    }

    /** Parênteses não geram nó. */
    @Override
    public No visitAgrupada(TurtleDSLParser.AgrupadaContext contexto) {
        return visit(contexto.expressao());
    }

    private Expressao.Chamada chamada(TurtleDSLParser.ChamadaContext contexto) {
        List<Expressao> argumentos = contexto.argumentos() == null
                ? List.of()
                : contexto.argumentos().expressao().stream().map(this::expressao).toList();
        return new Expressao.Chamada(posicao(contexto.getStart()),
                contexto.IDENT().getText(), argumentos);
    }

    // ------------------------------------------------------------ apoio

    private static Posicao posicao(Token token) {
        // O ANTLR conta colunas a partir de 0.
        return new Posicao(token.getLine(), token.getCharPositionInLine() + 1);
    }

    /** Acha a constante que se escreve como {@code texto} no código-fonte. */
    private static <T> T porTexto(T[] constantes, Function<T, String> escrita, String texto) {
        return Arrays.stream(constantes)
                .filter(constante -> escrita.apply(constante).equals(texto))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("símbolo desconhecido: " + texto));
    }

    /** O lexer só entrega strings fechadas e com escapes conhecidos. */
    private static String semAspasNemEscapes(String literal) {
        var texto = new StringBuilder();
        for (int i = 1; i < literal.length() - 1; i++) {
            char c = literal.charAt(i);
            if (c == '\\') {
                char escapado = literal.charAt(++i);
                c = switch (escapado) {
                    case 'n' -> '\n';
                    case 't' -> '\t';
                    default -> escapado; // aspas ou barra invertida
                };
            }
            texto.append(c);
        }
        return texto.toString();
    }
}
