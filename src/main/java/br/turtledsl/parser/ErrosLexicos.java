package br.turtledsl.parser;

import br.turtledsl.ast.Posicao;
import br.turtledsl.errors.Erro;
import br.turtledsl.errors.Fase;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.Token;

/**
 * Levanta os erros léxicos a partir dos tokens. A gramática tem uma regra para cada
 * entrada inválida, então o lexer nunca falha e todos os erros saem de uma vez.
 */
final class ErrosLexicos {

    private static final int MAXIMO_DE_CASAS_DECIMAIS = 5;

    private ErrosLexicos() {
    }

    static List<Erro> em(List<Token> tokens) {
        var erros = new ArrayList<Erro>();
        for (Token token : tokens) {
            String mensagem = switch (token.getType()) {
                case TurtleDSLLexer.CARACTERE_INVALIDO ->
                        "caractere inválido " + descreverCaractere(token.getText());
                case TurtleDSLLexer.STRING_ABERTA -> "string não terminada";
                case TurtleDSLLexer.STRING_ESCAPE_INVALIDO ->
                        "escape inválido em string (use \\\", \\\\, \\n ou \\t)";
                case TurtleDSLLexer.INT_LIT -> cabeEmInt(token.getText())
                        ? null
                        : "número inteiro grande demais: " + token.getText();
                case TurtleDSLLexer.FLOAT_LIT -> erroNoFloat(token.getText());
                default -> null;
            };
            if (mensagem != null) {
                var posicao = new Posicao(token.getLine(), token.getCharPositionInLine() + 1);
                erros.add(new Erro(Fase.LEXICA, posicao, mensagem));
            }
        }
        return erros;
    }

    /** Caracteres que não aparecem na tela são mostrados pelo código Unicode. */
    private static String descreverCaractere(String caractere) {
        int codigo = caractere.codePointAt(0);
        boolean invisivel = Character.isISOControl(codigo)
                || Character.isSpaceChar(codigo)
                || Character.getType(codigo) == Character.FORMAT;
        return invisivel ? "U+%04X".formatted(codigo) : "'" + caractere + "'";
    }

    /** @return a mensagem de erro, ou {@code null} se o literal for aceito */
    private static String erroNoFloat(String literal) {
        int casas = literal.length() - literal.indexOf('.') - 1;
        if (casas > MAXIMO_DE_CASAS_DECIMAIS) {
            return "número com mais de " + MAXIMO_DE_CASAS_DECIMAIS + " casas decimais: " + literal;
        }
        // Um valor que não cabe em double seria convertido para infinito.
        return Double.isInfinite(Double.parseDouble(literal))
                ? "número real grande demais: " + literal
                : null;
    }

    private static boolean cabeEmInt(String digitos) {
        try {
            Integer.parseInt(digitos);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
