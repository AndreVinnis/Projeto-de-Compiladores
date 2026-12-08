package br.turtledsl.parser;

import br.turtledsl.ast.Programa;
import br.turtledsl.errors.Erro;
import java.util.List;
import java.util.Optional;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

/** Executa as análises léxica e sintática e constrói a AST. */
public final class AnalisadorSintatico {

    private static final String MARCA_DE_ORDEM_DE_BYTES = "﻿";

    private AnalisadorSintatico() {
    }

    /**
     * @param programa AST, presente somente quando não há erro
     * @param erros    todos léxicos ou todos sintáticos, pois um erro léxico impede o parser
     */
    public record Resultado(Optional<Programa> programa, List<Erro> erros) {
    }

    public static Resultado analisar(String fonte) {
        // Alguns editores do Windows gravam essa marca no início de arquivos UTF-8.
        if (fonte.startsWith(MARCA_DE_ORDEM_DE_BYTES)) {
            fonte = fonte.substring(1);
        }

        var lexer = new TurtleDSLLexer(CharStreams.fromString(fonte));
        lexer.removeErrorListeners();
        var tokens = new CommonTokenStream(lexer);
        tokens.fill();

        List<Erro> errosLexicos = ErrosLexicos.em(tokens.getTokens());
        if (!errosLexicos.isEmpty()) {
            return new Resultado(Optional.empty(), errosLexicos);
        }

        var parser = new TurtleDSLParser(tokens);
        var estrategia = new EstrategiaDeErro();
        parser.removeErrorListeners();
        parser.setErrorHandler(estrategia);
        TurtleDSLParser.ProgramaContext arvore = parser.programa();

        List<Erro> errosSintaticos = estrategia.erros();
        return new Resultado(
                errosSintaticos.isEmpty()
                        ? Optional.of(new AstBuilder().construir(arvore))
                        : Optional.empty(),
                errosSintaticos);
    }
}
