package br.turtledsl.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.turtledsl.ast.Comando;
import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.Parametro;
import br.turtledsl.ast.Posicao;
import br.turtledsl.ast.Programa;
import br.turtledsl.lang.Tipo;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AstBuilderTest {

    private static Programa programa(String fonte) {
        var resultado = AnalisadorSintatico.analisar(fonte);
        assertEquals(List.of(), resultado.erros());
        return resultado.programa().orElseThrow();
    }

    private static <T extends Comando> T unico(Class<T> classe, String fonte) {
        var comandos = programa(fonte).comandos();
        assertEquals(1, comandos.size());
        return classe.cast(comandos.getFirst());
    }

    /** Valor de {@code x = <fonte>;}, que começa na coluna 5. */
    private static Expressao expressao(String fonte) {
        return unico(Comando.Atribuicao.class, "x = " + fonte + ";").valor();
    }

    /** Escreve a árvore com um par de parênteses por operação. */
    private static String agrupamento(Expressao expressao) {
        return switch (expressao) {
            case Expressao.Binaria b -> "(" + agrupamento(b.esquerda()) + " "
                    + b.operador().simbolo() + " " + agrupamento(b.direita()) + ")";
            case Expressao.Unaria u ->
                    "(" + u.operador().simbolo() + agrupamento(u.operando()) + ")";
            case Expressao.Variavel v -> v.nome();
            case Expressao.LiteralInt i -> String.valueOf(i.valor());
            case Expressao.LiteralFloat f -> String.valueOf(f.valor());
            case Expressao.LiteralString s -> s.valor();
            case Expressao.LiteralBool b -> String.valueOf(b.valor());
            case Expressao.Chamada c -> c.nome() + "(...)";
        };
    }

    private static Posicao em(int linha, int coluna) {
        return new Posicao(linha, coluna);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '#', value = {
        "a + b * c             # (a + (b * c))",
        "a * b + c             # ((a * b) + c)",
        "a - b - c             # ((a - b) - c)",
        "a / b % c * d         # (((a / b) % c) * d)",
        "a + b < c - d         # ((a + b) < (c - d))",
        "a < b == c >= d       # ((a < b) == (c >= d))",
        "a == b != c           # ((a == b) != c)",
        "a <= b > c            # ((a <= b) > c)",
        "a == b && c           # ((a == b) && c)",
        "a || b && c || d      # ((a || (b && c)) || d)",
        "-a * b                # ((-a) * b)",
        "!a && b               # ((!a) && b)",
        "!!a                   # (!(!a))",
        "- - 1                 # (-(-1))",
        "a - -b                # (a - (-b))",
        "(a + b) * c           # ((a + b) * c)",
        "a - (b - c)           # (a - (b - c))",
        "-(a + b)              # (-(a + b))"
    })
    void respeitaPrecedenciaEAssociatividade(String fonte, String esperado) {
        assertEquals(esperado, agrupamento(expressao(fonte)));
    }

    @Test
    void literaisVariavelEChamada() {
        assertEquals(new Expressao.LiteralInt(em(1, 5), 42), expressao("42"));
        assertEquals(new Expressao.LiteralInt(em(1, 5), Integer.MAX_VALUE),
                expressao("2147483647"));
        assertEquals(new Expressao.LiteralFloat(em(1, 5), 0.7), expressao("0.7"));
        assertEquals(new Expressao.LiteralBool(em(1, 5), true), expressao("true"));
        assertEquals(new Expressao.LiteralBool(em(1, 5), false), expressao("false"));
        assertEquals(new Expressao.Variavel(em(1, 5), "tam"), expressao("tam"));
        assertEquals(new Expressao.Chamada(em(1, 5), "posx", List.of()), expressao("posx()"));
        assertEquals(
                new Expressao.Chamada(em(1, 5), "random", List.of(
                        new Expressao.LiteralInt(em(1, 12), 1),
                        new Expressao.LiteralInt(em(1, 15), 6))),
                expressao("random(1, 6)"));
    }

    @Test
    void stringPerdeAsAspasEResolveOsEscapes() {
        // No código-fonte: "a\"b\\c\nd\te"
        assertEquals(new Expressao.LiteralString(em(1, 5), "a\"b\\c\nd\te"),
                expressao("\"a\\\"b\\\\c\\nd\\te\""));
        assertEquals(new Expressao.LiteralString(em(1, 5), ""), expressao("\"\""));
        // Barra escapada seguida de 'n' não é quebra de linha.
        assertEquals(new Expressao.LiteralString(em(1, 5), "\\n"), expressao("\"\\\\n\""));
    }

    @Test
    void binariaUsaAPosicaoDoOperadorEParentesesNaoGeramNo() {
        assertEquals(
                new Expressao.Binaria(em(1, 8), Expressao.OperadorBinario.DIVISAO,
                        new Expressao.LiteralInt(em(1, 6), 1),
                        new Expressao.LiteralInt(em(1, 10), 2)),
                expressao("(1 / 2)"));
        assertEquals(
                new Expressao.Unaria(em(1, 5), Expressao.OperadorUnario.NEGACAO,
                        new Expressao.Variavel(em(1, 7), "a")),
                expressao("-(a)"));
    }

    @Test
    void declaracaoEAtribuicao() {
        for (Tipo tipo : Tipo.values()) {
            var declaracao = unico(Comando.Declaracao.class, tipo.nome() + " v = w;");

            assertEquals(tipo, declaracao.tipo());
            assertEquals("v", declaracao.nome());
        }
        assertEquals(
                new Comando.Declaracao(em(1, 1), Tipo.INT, "n",
                        new Expressao.LiteralInt(em(1, 9), 1)),
                unico(Comando.Declaracao.class, "int n = 1;"));
        assertEquals(
                new Comando.Atribuicao(em(1, 1), "x", new Expressao.LiteralInt(em(1, 5), 1)),
                unico(Comando.Atribuicao.class, "x = 1;"));
    }

    @Test
    void definicaoDeFuncaoEDeProcedimento() {
        var funcao = unico(Comando.Definicao.class,
                "def float soma(float a, int b) { return a + b; }");

        assertEquals(em(1, 1), funcao.posicao());
        assertEquals(Optional.of(Tipo.FLOAT), funcao.retorno());
        assertEquals("soma", funcao.nome());
        assertEquals(List.of(
                new Parametro(em(1, 16), Tipo.FLOAT, "a"),
                new Parametro(em(1, 25), Tipo.INT, "b")), funcao.parametros());
        assertEquals(em(1, 32), funcao.corpo().posicao());
        var retorno = (Comando.Retorno) funcao.corpo().comandos().getFirst();
        assertTrue(retorno.valor().isPresent());

        var procedimento = unico(Comando.Definicao.class, "def p() { return; }");

        assertEquals(Optional.empty(), procedimento.retorno());
        assertEquals(List.of(), procedimento.parametros());
        assertEquals(new Comando.Retorno(em(1, 11), Optional.empty()),
                procedimento.corpo().comandos().getFirst());
    }

    @Test
    void chamadaComoComando() {
        assertEquals(
                new Comando.ChamadaComando(em(1, 1),
                        new Expressao.Chamada(em(1, 1), "p", List.of())),
                unico(Comando.ChamadaComando.class, "p();"));
    }

    @Test
    void seComESemSenao() {
        var completo = unico(Comando.Se.class, "if (a) { x = 1; } else { x = 2; x = 3; }");

        assertEquals(new Expressao.Variavel(em(1, 5), "a"), completo.condicao());
        assertEquals(1, completo.entao().comandos().size());
        assertEquals(2, completo.senao().orElseThrow().comandos().size());

        assertEquals(Optional.empty(), unico(Comando.Se.class, "if (a) { }").senao());
    }

    @Test
    void lacos() {
        var enquanto = unico(Comando.Enquanto.class, "while (a) { p(); }");
        assertEquals(em(1, 1), enquanto.posicao());
        assertEquals("a", agrupamento(enquanto.condicao()));
        assertEquals(1, enquanto.corpo().comandos().size());

        var repita = unico(Comando.Repita.class, "repeat n + 1 { p(); }");
        assertEquals(em(1, 1), repita.posicao());
        assertEquals("(n + 1)", agrupamento(repita.vezes()));
        assertEquals(1, repita.corpo().comandos().size());

        var para = unico(Comando.Para.class, "for i in 1..n { p(); }");
        assertEquals("i", para.variavel());
        assertEquals(new Expressao.LiteralInt(em(1, 10), 1), para.inicio());
        assertEquals(new Expressao.Variavel(em(1, 13), "n"), para.fim());
        assertEquals(1, para.corpo().comandos().size());
    }

    @Test
    void blocosAninhadosEPreenchimento() {
        var bloco = unico(Comando.Bloco.class, "{ { } }");
        assertEquals(List.of(new Comando.Bloco(em(1, 3), List.of())), bloco.comandos());

        var preenchimento = unico(Comando.Preenchimento.class, "fill \"red\" { forward 1; }");
        assertEquals(em(1, 1), preenchimento.posicao());
        assertEquals(new Expressao.LiteralString(em(1, 6), "red"), preenchimento.cor());
        assertEquals(1, preenchimento.corpo().comandos().size());
    }

    @Test
    void comandosDaTartarugaPadrao() {
        var comandos = programa("""
                forward 1;
                back 2;
                turn 3;
                pen up;
                pen down;
                color c;
                width 4;
                goto 5, 6;
                """).comandos();
        var nenhum = Optional.<Expressao.Variavel>empty();

        assertEquals(List.of(
                new Comando.Mover(em(1, 1), nenhum, Comando.Sentido.FRENTE,
                        new Expressao.LiteralInt(em(1, 9), 1)),
                new Comando.Mover(em(2, 1), nenhum, Comando.Sentido.TRAS,
                        new Expressao.LiteralInt(em(2, 6), 2)),
                new Comando.Girar(em(3, 1), nenhum, new Expressao.LiteralInt(em(3, 6), 3)),
                new Comando.Caneta(em(4, 1), nenhum, false),
                new Comando.Caneta(em(5, 1), nenhum, true),
                new Comando.MudarCor(em(6, 1), nenhum, new Expressao.Variavel(em(6, 7), "c")),
                new Comando.MudarEspessura(em(7, 1), nenhum,
                        new Expressao.LiteralInt(em(7, 7), 4)),
                new Comando.IrPara(em(8, 1), nenhum,
                        new Expressao.LiteralInt(em(8, 6), 5),
                        new Expressao.LiteralInt(em(8, 9), 6))),
                comandos);
    }

    @Test
    void prefixoViraAlvoEDaAPosicaoDoComando() {
        var comandos = programa("""
                a.forward 1;
                a.back 1;
                a.turn 1;
                a.pen up;
                a.color c;
                a.width 1;
                a.goto 1, 2;
                """).comandos();

        assertEquals(7, comandos.size());
        for (int i = 0; i < comandos.size(); i++) {
            var comando = (Comando.ComandoTartaruga) comandos.get(i);

            assertEquals(em(i + 1, 1), comando.posicao());
            assertEquals(Optional.of(new Expressao.Variavel(em(i + 1, 1), "a")), comando.alvo());
        }
    }

    @Test
    void definicoesEComandosMantemAOrdemDoFonte() {
        var comandos = programa("int a = 1;\ndef p() { }\n  p();").comandos();

        assertEquals(
                List.of(Comando.Declaracao.class, Comando.Definicao.class,
                        Comando.ChamadaComando.class),
                comandos.stream().<Class<?>>map(Object::getClass).toList());
        assertEquals(em(3, 3), comandos.getLast().posicao());
    }

    @Test
    void programaVazio() {
        assertEquals(new Programa(List.of()), programa("// nada"));
    }
}
