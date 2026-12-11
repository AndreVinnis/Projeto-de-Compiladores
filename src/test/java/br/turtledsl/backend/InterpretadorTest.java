package br.turtledsl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.turtledsl.ast.Posicao;
import br.turtledsl.errors.ErroExecucaoException;
import br.turtledsl.lang.Cores;
import br.turtledsl.parser.AnalisadorSintatico;
import br.turtledsl.semantic.AnalisadorSemantico;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class InterpretadorTest {

    @Test
    void interpretaEstrelaComAreaEOrdemDeSobreposicao() throws IOException {
        String fonte = Files.readString(Path.of("examples/validos/estrela.tdl"));

        Desenho desenho = interpretar(fonte);

        assertEquals(6, desenho.elementos().size());
        assertInstanceOf(Desenho.Area.class, desenho.elementos().get(0));
        assertEquals(Color.YELLOW, ((Desenho.Area) desenho.elementos().get(0)).cor());
        assertEquals(5, desenho.elementos().stream()
                .filter(Desenho.Segmento.class::isInstance).count());
    }

    @Test
    void interpretaRepeatWhileEForInclusivo() {
        Desenho desenho = interpretar("""
                int soma = 0;
                for i in 1..3 {
                    soma = soma + i;
                }
                repeat soma {
                    forward 1;
                    turn 90;
                }
                int n = 0;
                while (n < 2) {
                    forward 1;
                    n = n + 1;
                }
                """);

        assertEquals(8, desenho.elementos().size());
        assertEquals(-1, ((Desenho.Segmento) desenho.elementos().get(6)).y2()
                - ((Desenho.Segmento) desenho.elementos().get(6)).y1(), 0.00001);
    }

    @Test
    void interpretaRecursaoDaArvore() {
        Desenho desenho = interpretar("""
                def arvore(float tam, int nivel) {
                    if (nivel == 0) { return; }
                    forward tam;
                    turn -30;
                    arvore(tam * 0.7, nivel - 1);
                    turn 60;
                    arvore(tam * 0.7, nivel - 1);
                    turn -30;
                    back tam;
                }
                arvore(10, 3);
                """);

        assertEquals(14, desenho.elementos().size());
    }

    @Test
    void funcaoRetornaECoageIntParaFloat() {
        Desenho desenho = interpretar("""
                def float dobro(float x) { return x * 2; }
                float resultado = dobro(3);
                forward resultado;
                """);

        assertEquals(6, ((Desenho.Segmento) desenho.elementos().get(0)).y2());
    }

    @Test
    void escoposInternosEncobremSemAlterarVariavelExterna() {
        Desenho desenho = interpretar("""
                int lado = 4;
                {
                    int lado = 9;
                    forward lado;
                }
                forward lado;
                """);

        assertEquals(9, ((Desenho.Segmento) desenho.elementos().get(0)).y2());
        assertEquals(13, ((Desenho.Segmento) desenho.elementos().get(1)).y2());
    }

    @Test
    void funcaoEnxergaSomenteGlobaisDeclaradasAntesDela() {
        Desenho desenho = interpretar("""
                int base = 2;
                def int soma(int valor) { return base + valor; }
                base = 4;
                forward soma(3);
                """);

        assertEquals(7, ((Desenho.Segmento) desenho.elementos().get(0)).y2());
    }

    @Test
    void tartarugasSeparadasPreservamEstadoECompartilhamOrdemDoDesenho() {
        Desenho desenho = interpretar("""
                turtle outra = new_turtle(5, 6);
                outra.forward 10;
                forward 2;
                """);

        assertEquals(new Desenho.Segmento(5, 6, 5, 16, Color.BLACK, 1),
                desenho.elementos().get(0));
        assertEquals(new Desenho.Segmento(0, 0, 0, 2, Color.BLACK, 1),
                desenho.elementos().get(1));
    }

    @Test
    void fillColetaCaminhoMesmoComCanetaLevantadaEEmChamadasDeFuncao() {
        Desenho desenho = interpretar("""
                def desenhar() {
                    pen up;
                    forward 10;
                    pen down;
                    goto 10, 10;
                }
                fill "red" {
                    desenhar();
                    forward 5;
                }
                """);

        Desenho.Area area = assertInstanceOf(Desenho.Area.class, desenho.elementos().get(0));
        assertEquals(List.of(
                new Desenho.Ponto(0, 0),
                new Desenho.Ponto(0, 10),
                new Desenho.Ponto(10, 10),
                new Desenho.Ponto(10, 15)), area.vertices());
        assertEquals(Cores.deTexto("red").orElseThrow(), area.cor());
        assertEquals(2, desenho.elementos().stream()
                .filter(Desenho.Segmento.class::isInstance).count());
    }

    @Test
    void fillAninhadoMantemAreasEAtualizaOsDoisCaminhos() {
        Desenho desenho = interpretar("""
                fill "red" {
                    forward 1;
                    fill "blue" {
                        turn 90;
                        forward 1;
                        forward 1;
                    }
                    forward 1;
                }
                """);

        assertEquals(2, desenho.elementos().stream()
                .filter(Desenho.Area.class::isInstance).count());
        Desenho.Area externa = (Desenho.Area) desenho.elementos().get(0);
        Desenho.Area interna = (Desenho.Area) desenho.elementos().get(2);
        assertEquals(5, externa.vertices().size());
        assertEquals(3, interna.vertices().size());
    }

    @Test
    void forPermiteDeclararVariavelNoCorpoEmTodasAsVoltas() {
        Desenho desenho = interpretar("""
                for i in 1..3 {
                    int passo = i;
                    forward passo;
                }
                """);

        assertEquals(3, desenho.elementos().size());
        assertEquals(6, ((Desenho.Segmento) desenho.elementos().get(2)).y2());
    }

    @Test
    void zeroNegativoNaoEMenorQueZero() {
        Desenho desenho = interpretar("""
                float zero = 0.0;
                if (-zero < 0) { forward 1; }
                """);

        assertTrue(desenho.elementos().isEmpty());
    }

    @Test
    void estouroDeFloatProduzErroDeExecucao() {
        String grande = "1" + "0".repeat(308) + ".0";

        assertPosicaoErro("float x = " + grande + ";\nx = x * x;", new Posicao(2, 7));
        assertPosicaoErro("float x = " + grande + ";\nx = x + x;", new Posicao(2, 7));
        assertPosicaoErro("float x = " + grande + ";\nforward x;\nforward x;",
                new Posicao(3, 1));
    }

    @Test
    void errosDeExecucaoApontamPosicaoDoNoCulpado() {
        assertPosicaoErro("float x = 1.0 / 0;", new Posicao(1, 15));
        assertPosicaoErro("float x = sqrt(-1);", new Posicao(1, 11));
        assertPosicaoErro("color c = rgb(256, 0, 0);", new Posicao(1, 11));
        assertPosicaoErro("width 0;", new Posicao(1, 1));
    }

    @Test
    void recursaoExcessivaProduzErroDeExecucao() {
        ErroExecucaoException erro = assertThrows(ErroExecucaoException.class, () ->
                interpretar("def repetir() { repetir(); } repetir();"));

        assertTrue(erro.getMessage().contains("recursão excessiva"));
        assertEquals(new Posicao(1, 17), erro.erro().posicao());
    }

    private static Desenho interpretar(String fonte) {
        var analise = AnalisadorSintatico.analisar(fonte);
        assertTrue(analise.erros().isEmpty(), analise.erros()::toString);
        var programa = analise.programa().orElseThrow();
        assertTrue(new AnalisadorSemantico().analisar(programa).isEmpty());
        return new Interpretador(new Random(17)).interpretar(programa);
    }

    private static void assertPosicaoErro(String fonte, Posicao posicao) {
        var analise = AnalisadorSintatico.analisar(fonte);
        var programa = analise.programa().orElseThrow();
        assertTrue(new AnalisadorSemantico().analisar(programa).isEmpty());

        ErroExecucaoException erro = assertThrows(ErroExecucaoException.class,
                () -> new Interpretador().interpretar(programa));

        assertEquals(posicao, erro.erro().posicao());
    }
}
