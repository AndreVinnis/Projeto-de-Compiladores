package br.turtledsl.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.Posicao;
import br.turtledsl.errors.ErroExecucaoException;
import br.turtledsl.lang.Tipo;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ExpressoesTest {

    private static final Posicao POSICAO = new Posicao(1, 1);

    @Test
    void operadoresAritmeticosPromovemERedondam() {
        var interpretador = new Interpretador();

        assertEquals(3, interpretador.avaliarExpressao(binaria(
                Expressao.OperadorBinario.DIVISAO, inteiro(7), inteiro(2))));
        assertEquals(0.33333, interpretador.avaliarExpressao(binaria(
                Expressao.OperadorBinario.DIVISAO, decimal(1), inteiro(3))));
        assertEquals(0.123457, interpretador.avaliarExpressao(binaria(
                Expressao.OperadorBinario.SOMA,
                decimal(0.123456), decimal(0.000001))));
        assertEquals("TurtleDSL", interpretador.avaliarExpressao(binaria(
                Expressao.OperadorBinario.SOMA, texto("Turtle"), texto("DSL"))));
    }

    @Test
    void curtoCircuitoNaoAvaliaOperandoDireito() {
        var interpretador = new Interpretador();
        var divisaoPorZero = binaria(Expressao.OperadorBinario.DIVISAO, inteiro(1), inteiro(0));

        assertFalse((Boolean) interpretador.avaliarExpressao(binaria(
                Expressao.OperadorBinario.E, bool(false), binaria(
                        Expressao.OperadorBinario.IGUAL, divisaoPorZero, inteiro(0)))));
        assertTrue((Boolean) interpretador.avaliarExpressao(binaria(
                Expressao.OperadorBinario.OU, bool(true), binaria(
                        Expressao.OperadorBinario.IGUAL, divisaoPorZero, inteiro(0)))));
    }

    @Test
    void funcoesEmbutidasEConversaoDeCorFuncionam() {
        var interpretador = new Interpretador(new Random(5));

        assertEquals(0.5, interpretador.avaliarExpressao(chamada("sin", decimal(30))));
        assertEquals(1.41421, interpretador.avaliarExpressao(chamada("sqrt", inteiro(2))));
        assertEquals(new Color(10, 20, 30),
                interpretador.avaliarExpressao(chamada("rgb", inteiro(10), inteiro(20), inteiro(30))));
        assertEquals(Color.RED, interpretador.coagir("red", Tipo.COLOR, texto("red")));
        var tartaruga = (Tartaruga) interpretador.avaliarExpressao(
                chamada("new_turtle", inteiro(3), inteiro(-2)));
        assertEquals(3, tartaruga.x());
        assertEquals(-2, tartaruga.y());
    }

    @Test
    void randomIntEFloatSaoReprodutiveis() {
        var primeiro = new Interpretador(new Random(9));
        var segundo = new Interpretador(new Random(9));
        var chamadaInt = chamada("random", inteiro(1), inteiro(6));
        var chamadaFloat = chamada("random", decimal(1), inteiro(6));

        assertEquals(primeiro.avaliarExpressao(chamadaInt),
                segundo.avaliarExpressao(chamadaInt));
        assertEquals(primeiro.avaliarExpressao(chamadaFloat),
                segundo.avaliarExpressao(chamadaFloat));
        assertTrue(primeiro.avaliarExpressao(chamadaInt) instanceof Integer);
    }

    @Test
    void errosDeDivisaoRaizRgbEIntervaloApontamPosicaoDaExpressao() {
        var interpretador = new Interpretador();

        for (Expressao.OperadorBinario operador : List.of(
                Expressao.OperadorBinario.DIVISAO, Expressao.OperadorBinario.RESTO)) {
            assertEquals(POSICAO, assertThrows(ErroExecucaoException.class, () ->
                    interpretador.avaliarExpressao(binaria(
                            operador, inteiro(3), inteiro(0)))).erro().posicao());
            assertEquals(POSICAO, assertThrows(ErroExecucaoException.class, () ->
                    interpretador.avaliarExpressao(binaria(
                            operador, decimal(3), inteiro(0)))).erro().posicao());
        }
        assertEquals(POSICAO, assertThrows(ErroExecucaoException.class, () ->
                interpretador.avaliarExpressao(chamada("sqrt", inteiro(-1)))).erro().posicao());
        assertEquals(POSICAO, assertThrows(ErroExecucaoException.class, () ->
                interpretador.avaliarExpressao(chamada(
                        "rgb", inteiro(256), inteiro(0), inteiro(0)))).erro().posicao());
        assertEquals(POSICAO, assertThrows(ErroExecucaoException.class, () ->
                interpretador.avaliarExpressao(chamada(
                        "random", inteiro(4), inteiro(1)))).erro().posicao());
    }

    private static Expressao.LiteralInt inteiro(int valor) {
        return new Expressao.LiteralInt(POSICAO, valor);
    }

    private static Expressao.LiteralFloat decimal(double valor) {
        return new Expressao.LiteralFloat(POSICAO, valor);
    }

    private static Expressao.LiteralString texto(String valor) {
        return new Expressao.LiteralString(POSICAO, valor);
    }

    private static Expressao.LiteralBool bool(boolean valor) {
        return new Expressao.LiteralBool(POSICAO, valor);
    }

    private static Expressao.Binaria binaria(Expressao.OperadorBinario operador,
                                             Expressao esquerda, Expressao direita) {
        return new Expressao.Binaria(POSICAO, operador, esquerda, direita);
    }

    private static Expressao.Chamada chamada(String nome, Expressao... argumentos) {
        return new Expressao.Chamada(POSICAO, nome, List.of(argumentos));
    }
}
