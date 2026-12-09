package br.turtledsl.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.turtledsl.errors.Erro;
import br.turtledsl.parser.AnalisadorSintatico;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AnalisadorSemanticoTest {

    private static List<String> erros(String fonte) {
        var resultado = AnalisadorSintatico.analisar(fonte);
        assertEquals(List.of(), resultado.erros(), "o programa de teste precisa ser sintaticamente válido");
        List<Erro> encontrados = new AnalisadorSemantico().analisar(resultado.programa().orElseThrow());
        return encontrados.stream().map(Erro::toString).toList();
    }

    private static void assertErro(String esperado, String fonte) {
        assertEquals(List.of("Erro semântico " + esperado), erros(fonte));
    }

    // ---------- aceitos ----------

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "int x = 1; x = x + 1; float y = x;",
            "float y = 1 + 2.5; int z = 7 / 2; bool b = y > z && !(z == 3);",
            "string s = \"a\" + \"b\"; bool b = s == \"ab\";",
            "color a = \"red\"; color b = \"#FF8800\"; color c = rgb(1, 2, 3); bool d = a == c;",
            "turtle t = new_turtle(0, 0); turtle u = t; t.forward 1; u.pen up;",
            "int x = 1; { int x = 2; x = 3; } x = 4;",
            "for i in 1..3 { forward i; } for i in 1..3 { turn i; }",
            "int d = random(1, 6); float f = random(1, 6.5); float g = random(1, 6);",
            "def f(int a) { int a2 = a; } f(1);",
            "def int f(int n) { if (n == 0) { return 1; } else { return n * f(n - 1); } }",
            "def int f() { { return 1; } }",
            "def p() { return; } p();",
            "float x = sqrt(4); sqrt(4); color \"blue\"; fill \"#00ff00\" { forward 1; }",
            "int g = 1; def int f() { return g; }",
            "def f(float tam) { f(tam / 2); }",
            "def int f(int a) { while (a > 0) { a = a - 1; } return a; }",
    })
    void programaValidoNaoTemErros(String fonte) {
        assertEquals(List.of(), erros(fonte));
    }

    // ---------- escopo ----------

    @Test
    void variavelNaoDeclarada() {
        assertErro("[linha 2, coluna 9]: variável 'distancia' não declarada",
                "int passos = 4;\nforward distancia;");
    }

    @Test
    void usoAntesDaDeclaracao() {
        assertErro("[linha 1, coluna 1]: variável 'x' não declarada", "x = 1;\nint x = 2;");
    }

    @Test
    void declaracaoNaoEnxergaOProprioNome() {
        assertErro("[linha 1, coluna 9]: variável 'x' não declarada", "int x = x;");
    }

    @Test
    void variavelDoBlocoNaoVazaParaForaDele() {
        assertErro("[linha 2, coluna 9]: variável 'a' não declarada", "{ int a = 1; }\nforward a;");
    }

    @Test
    void redeclaracaoNoMesmoEscopo() {
        assertErro("[linha 1, coluna 12]: 'x' já foi declarado neste escopo",
                "int x = 1; int x = 2;");
    }

    @Test
    void variavelDoForNaoVazaParaForaDoLaco() {
        assertErro("[linha 1, coluna 38]: variável 'i' não declarada",
                "for i in 1..3 { forward i; } forward i;");
    }

    @Test
    void variavelDoForEOCorpoDividemOEscopo() {
        assertErro("[linha 1, coluna 17]: 'i' já foi declarado neste escopo",
                "for i in 1..3 { int i = 2; }");
    }

    @Test
    void parametroERepetidoNoCorpo() {
        assertErro("[linha 1, coluna 16]: 'a' já foi declarado neste escopo",
                "def f(int a) { int a = 1; }");
    }

    @Test
    void parametrosComONomeRepetido() {
        assertErro("[linha 1, coluna 14]: 'a' já foi declarado neste escopo",
                "def f(int a, int a) { }");
    }

    @Test
    void funcaoRepetida() {
        assertErro("[linha 2, coluna 1]: 'f' já foi declarado neste escopo",
                "def f() { }\ndef f() { }");
    }

    @Test
    void funcaoEVariavelDividemOMesmoEspacoDeNomes() {
        assertErro("[linha 1, coluna 12]: 'f' já foi declarado neste escopo",
                "int f = 1; def f() { }");
    }

    @Test
    void nomeDeEmbutidaNaoPodeSerRedeclarado() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 1]: 'sin' é uma função embutida e não pode ser redeclarada",
                "Erro semântico [linha 2, coluna 1]: 'cos' é uma função embutida e não pode ser redeclarada",
                "Erro semântico [linha 3, coluna 7]: 'random' é uma função embutida e não pode ser redeclarada",
                "Erro semântico [linha 4, coluna 1]: 'sqrt' é uma função embutida e não pode ser redeclarada"),
                erros("int sin = 1;\ndef cos() { }\ndef f(int random) { }\nfor sqrt in 1..2 { }"));
    }

    @Test
    void funcaoNaoEnxergaVariavelGlobalDeclaradaDepoisDela() {
        assertErro("[linha 1, coluna 22]: variável 'g' não declarada",
                "def int f() { return g; } int g = 1;");
    }

    @Test
    void recursaoMutuaNaoEhSuportada() {
        assertErro("[linha 1, coluna 11]: função 'b' não declarada",
                "def a() { b(); } def b() { a(); }");
    }

    @Test
    void nomeDeFuncaoNaoServeComoVariavel() {
        assertErro("[linha 1, coluna 35]: 'f' é uma função, não uma variável",
                "def int f() { return 1; } int x = f;");
    }

    @Test
    void embutidaNaoServeComoVariavel() {
        assertErro("[linha 1, coluna 9]: 'sin' é uma função, não uma variável", "int x = sin;");
    }

    @Test
    void variavelNaoServeComoFuncao() {
        assertErro("[linha 1, coluna 12]: 'x' é uma variável, não uma função", "int x = 1; x(2);");
    }

    // ---------- tipos ----------

    @Test
    void floatNaoViraInt() {
        assertErro("[linha 1, coluna 9]: tipo incompatível na declaração de 'n': esperado int, encontrado float",
                "int n = 2.5;");
    }

    @Test
    void atribuicaoComTipoErrado() {
        assertErro("[linha 2, coluna 5]: tipo incompatível na atribuição a 'b': esperado bool, encontrado int",
                "bool b = true;\nb = 1;");
    }

    @Test
    void stringMaisIntEErro() {
        assertErro("[linha 1, coluna 16]: o operador '+' não se aplica a string e int",
                "string s = \"a\" + 1;");
    }

    @Test
    void operacoesForaDaTabela() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 12]: o operador '&&' não se aplica a int e bool",
                "Erro semântico [linha 2, coluna 15]: o operador '-' não se aplica a bool e bool",
                "Erro semântico [linha 3, coluna 14]: o operador '<' não se aplica a string e string",
                "Erro semântico [linha 4, coluna 10]: o operador '!' não se aplica a int",
                "Erro semântico [linha 5, coluna 9]: o operador '-' não se aplica a bool"),
                erros("bool a = 1 && true;\nbool b = true - false;\nbool c = \"a\" < \"b\";\n"
                        + "bool d = !1;\nint e = -true;"));
    }

    @Test
    void turtleNaoSeCompara() {
        assertErro("[linha 3, coluna 12]: o operador '==' não se aplica a turtle e turtle",
                "turtle a = new_turtle(0, 0);\nturtle b = new_turtle(1, 1);\nbool c = a == b;");
    }

    @Test
    void igualdadeExigeMesmoTipo() {
        assertErro("[linha 1, coluna 16]: o operador '==' não se aplica a string e color",
                "bool b = \"red\" == rgb(1, 2, 3);");
    }

    @Test
    void erroNaOperacaoNaoGeraCascata() {
        // O operando inválido não deve provocar um segundo erro na declaração nem no "+" externo.
        assertErro("[linha 1, coluna 17]: o operador '+' não se aplica a string e int",
                "string s = (\"a\" + 1) + \"b\";");
    }

    @Test
    void divisaoInteiraDaInt() {
        assertErro("[linha 1, coluna 11]: tipo incompatível na declaração de 'x': esperado int, encontrado float",
                "int x = 7 / 2.0;");
    }

    @Test
    void condicaoPrecisaSerBool() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 5]: tipo incompatível na condição do if: esperado bool, encontrado int",
                "Erro semântico [linha 2, coluna 8]: tipo incompatível na condição do while: esperado bool, encontrado float"),
                erros("if (1) { }\nwhile (2.0) { }"));
    }

    @Test
    void repeatEForExigemInt() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 8]: tipo incompatível na quantidade do repeat: esperado int, encontrado float",
                "Erro semântico [linha 2, coluna 13]: tipo incompatível no fim do for: esperado int, encontrado float",
                "Erro semântico [linha 3, coluna 10]: tipo incompatível no início do for: esperado int, encontrado float"),
                erros("repeat 2.5 { }\nfor i in 0..1.5 { }\nfor j in 0.5..1 { }"));
    }

    // ---------- cores ----------

    @Test
    void corInvalidaEmLiteral() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 11]: cor inválida \"banana\"",
                "Erro semântico [linha 2, coluna 7]: cor inválida \"Red\"",
                "Erro semântico [linha 3, coluna 6]: cor inválida \"#FFF\""),
                erros("color c = \"banana\";\ncolor \"Red\";\nfill \"#FFF\" { }"));
    }

    @Test
    void variavelStringNaoViraColor() {
        assertErro("[linha 2, coluna 11]: tipo incompatível na declaração de 'c': esperado color, encontrado string",
                "string s = \"red\";\ncolor c = s;");
    }

    @Test
    void literalStringSoViraColorOndeSeEsperaColor() {
        assertErro("[linha 1, coluna 9]: tipo incompatível na declaração de 'x': esperado int, encontrado string",
                "int x = \"red\";");
    }

    // ---------- comandos do domínio ----------

    @Test
    void comandosDoDominioConferemOsArgumentos() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 9]: tipo incompatível no forward: esperado float, encontrado string",
                "Erro semântico [linha 2, coluna 6]: tipo incompatível no back: esperado float, encontrado bool",
                "Erro semântico [linha 3, coluna 6]: tipo incompatível no turn: esperado float, encontrado string",
                "Erro semântico [linha 4, coluna 7]: tipo incompatível no width: esperado float, encontrado color",
                "Erro semântico [linha 5, coluna 7]: tipo incompatível no color: esperado color, encontrado int",
                "Erro semântico [linha 6, coluna 6]: tipo incompatível na coordenada x do goto: esperado float, encontrado string",
                "Erro semântico [linha 6, coluna 11]: tipo incompatível na coordenada y do goto: esperado float, encontrado bool",
                "Erro semântico [linha 7, coluna 6]: tipo incompatível na cor do fill: esperado color, encontrado float"),
                erros("forward \"dez\";\nback true;\nturn \"a\";\nwidth rgb(1, 2, 3);\ncolor 1;\n"
                        + "goto \"a\", false;\nfill 1.5 { }"));
    }

    @Test
    void prefixoPrecisaSerTurtle() {
        assertEquals(List.of(
                "Erro semântico [linha 2, coluna 1]: o prefixo 'a' deve ser turtle, mas é int",
                "Erro semântico [linha 3, coluna 1]: variável 'b' não declarada"),
                erros("int a = 1;\na.forward 10;\nb.turn 5;"));
    }

    @Test
    void comandoComPrefixoConfereOArgumento() {
        assertErro("[linha 2, coluna 11]: tipo incompatível no forward: esperado float, encontrado string",
                "turtle t = new_turtle(0, 0);\nt.forward \"a\";");
    }

    // ---------- chamadas ----------

    @Test
    void funcaoNaoDeclarada() {
        assertErro("[linha 1, coluna 1]: função 'quadrado' não declarada", "quadrado(10);");
    }

    @Test
    void numeroErradoDeArgumentos() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 11]: 'sqrt' espera 1 argumento, mas recebeu 2",
                "Erro semântico [linha 2, coluna 11]: 'random' espera 2 argumentos, mas recebeu 0",
                "Erro semântico [linha 4, coluna 1]: 'f' espera 2 argumentos, mas recebeu 1"),
                erros("float a = sqrt(1, 2);\nfloat b = random();\ndef f(int x, int y) { }\nf(1);"));
    }

    @Test
    void tipoErradoDeArgumento() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 16]: tipo incompatível no argumento 1 de 'sqrt': esperado float, encontrado string",
                "Erro semântico [linha 2, coluna 18]: tipo incompatível no argumento 2 de 'rgb': esperado int, encontrado float"),
                erros("float a = sqrt(\"nove\");\ncolor c = rgb(1, 2.5, 3);"));
    }

    @Test
    void argumentoIntServeParaParametroFloat() {
        assertEquals(List.of(), erros("def f(float x) { } f(1); turtle t = new_turtle(1, 2);"));
    }

    @Test
    void procedimentoNaoServeComoValor() {
        assertErro("[linha 2, coluna 9]: o procedimento 'p' não devolve valor",
                "def p() { }\nint v = p();");
    }

    @Test
    void tipoDeRetornoDaChamadaEUsado() {
        assertErro("[linha 2, coluna 9]: tipo incompatível na declaração de 'v': esperado int, encontrado float",
                "def float f() { return 1.5; }\nint v = f();");
    }

    @Test
    void randomComIntDaIntEComFloatDaFloat() {
        assertEquals(List.of(
                "Erro semântico [linha 2, coluna 9]: tipo incompatível na declaração de 'b': esperado int, encontrado float"),
                erros("int a = random(1, 6);\nint b = random(1, 6.5);"));
    }

    // ---------- return ----------

    @Test
    void retornoComTipoErrado() {
        assertErro("[linha 1, coluna 22]: tipo incompatível no return: esperado int, encontrado string",
                "def int f() { return \"a\"; }");
    }

    @Test
    void retornoSemValorEmFuncao() {
        assertErro("[linha 1, coluna 15]: a função 'f' deve devolver um valor do tipo int",
                "def int f() { return; }");
    }

    @Test
    void retornoComValorEmProcedimento() {
        assertErro("[linha 1, coluna 11]: o procedimento 'p' não pode devolver valor",
                "def p() { return 1; }");
    }

    @Test
    void retornoForaDeFuncao() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 1]: return fora de função ou procedimento",
                "Erro semântico [linha 3, coluna 5]: return fora de função ou procedimento"),
                erros("return;\nif (true) {\n    return;\n}"));
    }

    @Test
    void funcaoComCaminhoSemRetorno() {
        assertErro("[linha 1, coluna 1]: a função 'f' pode terminar sem return em algum caminho",
                "def int f(int a) { if (a > 0) { return a; } }");
    }

    @Test
    void lacoNaoGaranteRetorno() {
        assertErro("[linha 1, coluna 1]: a função 'f' pode terminar sem return em algum caminho",
                "def int f() { while (true) { return 1; } }");
    }

    @Test
    void erroDentroDoCorpoDaFuncaoENoCorpoDoLaco() {
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 31]: variável 'y' não declarada",
                "Erro semântico [linha 2, coluna 31]: variável 'z' não declarada"),
                erros("def f(int x) { repeat 2 { x = y; } }\ndef g() { for i in 1..2 { i = z; } }"));
    }

    @Test
    void errosSaemOrdenadosPorPosicao() {
        var lista = erros("forward a;\nint x = \"s\";\nturn b;");
        assertEquals(List.of(
                "Erro semântico [linha 1, coluna 9]: variável 'a' não declarada",
                "Erro semântico [linha 2, coluna 9]: tipo incompatível na declaração de 'x': esperado int, encontrado string",
                "Erro semântico [linha 3, coluna 6]: variável 'b' não declarada"), lista);
    }
}
