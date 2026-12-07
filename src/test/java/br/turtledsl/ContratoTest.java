package br.turtledsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.turtledsl.ast.Comando;
import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.Posicao;
import br.turtledsl.ast.Programa;
import br.turtledsl.errors.Erro;
import br.turtledsl.errors.Fase;
import br.turtledsl.lang.Cores;
import br.turtledsl.lang.Embutida;
import br.turtledsl.lang.Tipo;
import java.awt.Color;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ContratoTest {

    /**
     * Também serve de exemplo de como montar uma AST à mão, para testar a semântica
     * e o interpretador sem depender do parser. Equivale a:
     *
     * <pre>
     * int lado = 50;
     * forward lado;
     * </pre>
     */
    @Test
    void astPodeSerMontadaAMao() {
        var declaracao = new Comando.Declaracao(new Posicao(1, 1), Tipo.INT, "lado",
                new Expressao.LiteralInt(new Posicao(1, 12), 50));
        var mover = new Comando.Mover(new Posicao(2, 1), Optional.empty(), Comando.Sentido.FRENTE,
                new Expressao.Variavel(new Posicao(2, 9), "lado"));

        var programa = new Programa(List.of(declaracao, mover));

        assertEquals(2, programa.comandos().size());
    }

    @Test
    void erroSegueOFormatoDoReadme() {
        var lexico = new Erro(Fase.LEXICA, new Posicao(1, 12), "caractere inválido '@'");
        var execucao = new Erro(Fase.EXECUCAO, new Posicao(2, 12), "divisão por zero");

        assertEquals("Erro léxico [linha 1, coluna 12]: caractere inválido '@'", lexico.toString());
        assertEquals("Erro de execução [linha 2, coluna 12]: divisão por zero", execucao.toString());
    }

    @Test
    void coresAceitamNomeEHexadecimal() {
        assertEquals(Optional.of(Color.RED), Cores.deTexto("red"));
        assertEquals(Optional.of(new Color(255, 136, 0)), Cores.deTexto("#FF8800"));
        assertTrue(Cores.deTexto("banana").isEmpty());
        assertTrue(Cores.deTexto("Red").isEmpty());
        assertTrue(Cores.deTexto("#FFF").isEmpty());
    }

    @Test
    void randomDevolveIntSomenteComDoisInteiros() {
        var random = Embutida.porNome("random").orElseThrow();

        assertEquals(Tipo.INT, random.retornoPara(List.of(Tipo.INT, Tipo.INT)));
        assertEquals(Tipo.FLOAT, random.retornoPara(List.of(Tipo.INT, Tipo.FLOAT)));
    }
}
