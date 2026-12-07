package br.turtledsl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.turtledsl.parser.TurtleDSLLexer;
import br.turtledsl.parser.TurtleDSLParser;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.junit.jupiter.api.Test;

/** Teste trivial: confirma que o ANTLR gerou o parser e que o JUnit executa. */
class BuildTest {

    @Test
    void parserAceitaProgramaVazio() {
        var lexer = new TurtleDSLLexer(CharStreams.fromString(""));
        var parser = new TurtleDSLParser(new CommonTokenStream(lexer));

        parser.programa();

        assertEquals(0, parser.getNumberOfSyntaxErrors());
    }
}
