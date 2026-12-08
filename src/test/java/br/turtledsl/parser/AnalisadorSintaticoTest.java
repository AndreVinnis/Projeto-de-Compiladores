package br.turtledsl.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.turtledsl.ast.Comando;
import br.turtledsl.errors.Erro;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AnalisadorSintaticoTest {

    private static List<String> erros(String fonte) {
        return AnalisadorSintatico.analisar(fonte).erros().stream().map(Erro::toString).toList();
    }

    private static Comando primeiroComando(String fonte) {
        var resultado = AnalisadorSintatico.analisar(fonte);
        assertEquals(List.of(), resultado.erros());
        return resultado.programa().orElseThrow().comandos().getFirst();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "// só um comentário",
        "﻿forward 10;",
        "int x = 10; x = x + 1;",
        "string s = \"a\\\"b\\\\c\\n\\t\";",
        "def p() { return; }",
        "def float dobro(float x) { return x * 2; }",
        "def color cor(color c, turtle t) { return c; }",
        "if (a && !b || c != d) { } else { }",
        "while (i <= 10) { i = i % 3; }",
        "repeat 4 { forward 50; turn -90; }",
        "for i in 1..36 { forward i * 3; }",
        "pen up; pen down; width 2; goto -50, 20; back 30;",
        "turtle a = new_turtle(0, 0); a.forward 50; a.pen up; a.color \"red\"; a.goto 1, 2;",
        "fill \"yellow\" { repeat 5 { forward 100; turn 144; } }",
        "{ int x = 1; { int x = 2; } }",
        "arvore(40.0, 6);"
    })
    void aceitaProgramaDaEspecificacao(String fonte) {
        assertEquals(List.of(), erros(fonte));
    }

    @Test
    void colorComValorInicialEDeclaracaoSemElaEComando() {
        assertInstanceOf(Comando.Declaracao.class,
                primeiroComando("color c = \"red\";"));
        assertInstanceOf(Comando.MudarCor.class,
                primeiroComando("color c;"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '#', quoteCharacter = '`', value = {
        "int x = 10 @ 2;     # Erro léxico [linha 1, coluna 12]: caractere inválido '@'",
        "string s = \"abc;   # Erro léxico [linha 1, coluna 12]: string não terminada",
        "int x = 99999999999;# Erro léxico [linha 1, coluna 9]: número inteiro grande demais: 99999999999",
        "int ação = 1;       # Erro léxico [linha 1, coluna 6]: caractere inválido 'ç'",
        "float x = 3.141592; # Erro léxico [linha 1, coluna 11]: número com mais de 5 casas decimais: 3.141592"
    })
    void descreveErroLexico(String fonte, String primeiroErro) {
        assertEquals(primeiroErro, erros(fonte).getFirst());
    }

    @Test
    void floatAceitaAteCincoCasasDecimais() {
        assertEquals(List.of(), erros("float x = 3.14159; float y = 0.00001;"));
        // Zeros à direita também contam como casas.
        assertEquals(1, erros("float x = 1.000000;").size());
    }

    @Test
    void rejeitaFloatQueViraInfinito() {
        var encontrados = erros("float x = " + "9".repeat(400) + ".0;");

        assertEquals(1, encontrados.size());
        assertTrue(encontrados.getFirst().contains("número real grande demais"));
    }

    @Test
    void rejeitaEscapeDesconhecido() {
        assertEquals(1, erros("string s = \"a\\qb\";").size());
        assertTrue(erros("string s = \"a\\qb\";").getFirst().contains("escape inválido"));
    }

    @Test
    void reportaTodosOsErrosLexicosENaoChamaOParser() {
        var encontrados = erros("@\nforward 10\n#");

        assertEquals(2, encontrados.size());
        assertTrue(encontrados.stream().allMatch(erro -> erro.startsWith("Erro léxico")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '#', quoteCharacter = '`', value = {
        "`forward 100\nturn 90;` # Erro sintático [linha 2, coluna 1]: esperado ';' antes de 'turn'",
        "int x;                  # Erro sintático [linha 1, coluna 6]: esperado '=', encontrado ';'",
        "int up = 1;             # Erro sintático [linha 1, coluna 5]: esperado um nome, encontrado 'up' (palavra reservada)",
        "forward ;               # Erro sintático [linha 1, coluna 9]: esperado uma expressão, encontrado ';'",
        "if x > 1 { }            # Erro sintático [linha 1, coluna 4]: esperado '(' antes de 'x'",
        "repeat 4 { forward 1;   # Erro sintático [linha 1, coluna 22]: esperado um comando ou '}', encontrado fim do arquivo",
        "{ def p() { } }         # Erro sintático [linha 1, coluna 3]: 'def' só é permitido no nível mais externo do programa"
    })
    void descreveErroSintatico(String fonte, String primeiroErro) {
        assertEquals(primeiroErro, erros(fonte).getFirst());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "float x = .5;",
        "float x = 5.;",
        "if (true) forward 1;",
        "if (true) { } else if (false) { }",
        "a.fill \"red\" { }",
        "x + 1;"
    })
    void rejeitaOQueAGramaticaNaoPreve(String fonte) {
        var encontrados = erros(fonte);

        assertTrue(!encontrados.isEmpty() && encontrados.getFirst().startsWith("Erro sintático"),
                () -> fonte + " -> " + encontrados);
    }
}
