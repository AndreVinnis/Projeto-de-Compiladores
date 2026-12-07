package br.turtledsl.parser;

import br.turtledsl.ast.Posicao;
import br.turtledsl.errors.Erro;
import br.turtledsl.errors.Fase;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.DefaultErrorStrategy;
import org.antlr.v4.runtime.InputMismatchException;
import org.antlr.v4.runtime.NoViableAltException;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.misc.IntervalSet;

/**
 * Mantém a recuperação de erros padrão do ANTLR e troca as mensagens, que são em
 * inglês, por mensagens em português no formato do projeto.
 */
final class EstrategiaDeErro extends DefaultErrorStrategy {

    private final List<Erro> erros = new ArrayList<>();

    List<Erro> erros() {
        return List.copyOf(erros);
    }

    @Override
    protected void reportMissingToken(Parser parser) {
        if (inErrorRecoveryMode(parser)) {
            return;
        }
        beginErrorCondition(parser);
        Token atual = parser.getCurrentToken();
        registrar(atual, "esperado " + descrever(parser, getExpectedTokens(parser))
                + " antes de " + descrever(atual));
    }

    @Override
    protected void reportUnwantedToken(Parser parser) {
        if (inErrorRecoveryMode(parser)) {
            return;
        }
        beginErrorCondition(parser);
        encontradoNoLugarDe(parser, parser.getCurrentToken(), getExpectedTokens(parser));
    }

    @Override
    protected void reportInputMismatch(Parser parser, InputMismatchException e) {
        encontradoNoLugarDe(parser, e.getOffendingToken(), e.getExpectedTokens());
    }

    @Override
    protected void reportNoViableAlternative(Parser parser, NoViableAltException e) {
        Token problema = e.getOffendingToken();
        registrar(problema, ehDefForaDoLugar(problema)
                ? mensagemDefForaDoLugar()
                : "construção inválida em " + descrever(problema));
    }

    private void encontradoNoLugarDe(Parser parser, Token problema, IntervalSet esperados) {
        if (ehDefForaDoLugar(problema)) {
            registrar(problema, mensagemDefForaDoLugar());
            return;
        }
        String mensagem = "esperado " + descrever(parser, esperados)
                + ", encontrado " + descrever(problema);
        if (esperados.contains(TurtleDSLParser.IDENT) && ehPalavraReservada(parser, problema)) {
            mensagem += " (palavra reservada)";
        }
        registrar(problema, mensagem);
    }

    private void registrar(Token token, String mensagem) {
        var posicao = new Posicao(token.getLine(), token.getCharPositionInLine() + 1);
        erros.add(new Erro(Fase.SINTATICA, posicao, mensagem));
    }

    private static boolean ehDefForaDoLugar(Token token) {
        return token.getText().equals("def");
    }

    private static String mensagemDefForaDoLugar() {
        return "'def' só é permitido no nível mais externo do programa";
    }

    private static boolean ehPalavraReservada(Parser parser, Token token) {
        String literal = parser.getVocabulary().getLiteralName(token.getType());
        return literal != null && Character.isLetter(literal.charAt(1));
    }

    private static String descrever(Token token) {
        return token.getType() == Token.EOF ? "fim do arquivo" : "'" + token.getText() + "'";
    }

    /** Resume o conjunto esperado, que pode ter dezenas de tokens. */
    private static String descrever(Parser parser, IntervalSet esperados) {
        // Só um comando pode começar por 'while', e só uma expressão, por um literal.
        if (esperados.contains(parser.getTokenType("'while'"))) {
            return esperados.contains(parser.getTokenType("'}'")) ? "um comando ou '}'" : "um comando";
        }
        if (esperados.contains(TurtleDSLParser.STRING_LIT)) {
            return "uma expressão";
        }
        var nomes = new ArrayList<String>();
        for (int tipo : esperados.toList()) {
            nomes.add(nomeDoToken(parser, tipo));
        }
        // Depois de uma expressão, qualquer operador serve, mas o útil é o que a encerra.
        for (String fecho : List.of("';'", "')'", "'{'")) {
            if (nomes.contains(fecho) && nomes.contains("'+'")) {
                return fecho;
            }
        }
        return String.join(" ou ", nomes);
    }

    private static String nomeDoToken(Parser parser, int tipo) {
        if (tipo == Token.EOF) {
            return "fim do arquivo";
        }
        return switch (tipo) {
            case TurtleDSLParser.IDENT -> "um nome";
            case TurtleDSLParser.INT_LIT -> "um número inteiro";
            default -> parser.getVocabulary().getDisplayName(tipo);
        };
    }
}
