package br.turtledsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Linha de comando. Os casos param no front-end de propósito, para não dependerem da
 * semântica nem do backend.
 */
class MainTest {

    @TempDir
    Path pasta;

    private final ByteArrayOutputStream saida = new ByteArrayOutputStream();
    private final ByteArrayOutputStream erros = new ByteArrayOutputStream();

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "--ast",
            "a.tdl b.tdl",
            "a.tdl --desconhecida",
            "a.tdl --svg",
            "a.tdl --svg --ast",
            "a.tdl --svg x.svg --svg y.svg"})
    void linhaDeComandoErradaMostraOUso(String linha) {
        String[] args = linha.isEmpty() ? new String[0] : linha.split(" ");

        assertEquals(Main.USO_INCORRETO, executar(args));
        assertTrue(texto(erros).contains("Uso: "), texto(erros));
    }

    @Test
    void arquivoInexistente() {
        assertEquals(Main.USO_INCORRETO, executar(pasta.resolve("nao_existe.tdl").toString()));
        assertTrue(texto(erros).startsWith("Arquivo não encontrado"), texto(erros));
    }

    @Test
    void arquivoQueNaoEstaEmUtf8() throws IOException {
        Path arquivo = pasta.resolve("latin1.tdl");
        Files.write(arquivo, "// ção".getBytes(StandardCharsets.ISO_8859_1));

        assertEquals(Main.USO_INCORRETO, executar(arquivo.toString()));
        assertTrue(texto(erros).startsWith("O arquivo não está em UTF-8"), texto(erros));
    }

    @Test
    void erroNoProgramaERelatadoSemImprimirAArvore() throws IOException {
        Path arquivo = programa("forward 100\nturn 90;\n");

        assertEquals(Main.ERRO_NO_PROGRAMA, executar(arquivo.toString(), "--ast"));
        assertTrue(texto(erros).startsWith("Erro sintático [linha 2, coluna 1]"), texto(erros));
        assertEquals("", texto(saida));
    }

    @Test
    void opcaoAstImprimeAArvore() throws IOException {
        // Variável não declarada: quando a semântica existir, a execução para nela.
        Path arquivo = programa("forward x;\n");

        executar("--ast", arquivo.toString());

        assertTrue(texto(saida).startsWith("Programa\n  Mover frente [1:1]\n"), texto(saida));
    }

    private int executar(String... args) {
        return Main.executar(args,
                new PrintStream(saida, true, StandardCharsets.UTF_8),
                new PrintStream(erros, true, StandardCharsets.UTF_8));
    }

    private Path programa(String fonte) throws IOException {
        return Files.writeString(pasta.resolve("programa.tdl"), fonte);
    }

    private static String texto(ByteArrayOutputStream fluxo) {
        return fluxo.toString(StandardCharsets.UTF_8);
    }
}
