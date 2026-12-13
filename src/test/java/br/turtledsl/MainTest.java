package br.turtledsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * Linha de comando. Nenhum caso abre a janela do desenho: eles param no front-end ou na
 * semântica, falham na execução ou usam {@code --svg}, que grava o arquivo em vez de abrir a
 * janela. O surefire ainda roda os testes sem interface gráfica.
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
        // Variável não declarada: a execução para na semântica, sem abrir a janela.
        Path arquivo = programa("forward x;\n");

        executar("--ast", arquivo.toString());

        assertTrue(texto(saida).startsWith("Programa\n  Mover frente [1:1]\n"), texto(saida));
    }

    @Test
    void opcaoSvgGravaOArquivoESaiComSucesso() throws IOException {
        Path arquivo = programa("forward 100;\n");
        Path svg = pasta.resolve("saida.svg");

        assertEquals(Main.SUCESSO, executar(arquivo.toString(), "--svg", svg.toString()));

        assertEquals("", texto(erros));
        String conteudo = Files.readString(svg, StandardCharsets.UTF_8);
        assertTrue(conteudo.contains("<line x1=\"0\" y1=\"0\" x2=\"0\" y2=\"-100\""), conteudo);
    }

    @Test
    void erroDeExecucaoSaiComUmENaoGravaOSvg() throws IOException {
        Path arquivo = programa("int zero = 0;\nforward 10 / zero;\n");
        Path svg = pasta.resolve("saida.svg");

        assertEquals(Main.ERRO_NO_PROGRAMA, executar(arquivo.toString(), "--svg", svg.toString()));

        assertEquals("Erro de execução [linha 2, coluna 12]: divisão por zero",
                texto(erros).strip());
        assertFalse(Files.exists(svg));
    }

    @Test
    void erroDeExecucaoSemSvgSaiComUm() throws IOException {
        Path arquivo = programa("forward sqrt(-1);\n");

        assertEquals(Main.ERRO_NO_PROGRAMA, executar(arquivo.toString()));

        assertTrue(texto(erros).startsWith("Erro de execução [linha 1, coluna 9]: "), texto(erros));
    }

    @Test
    void svgEmPastaInexistenteSaiComDois() throws IOException {
        Path arquivo = programa("forward 100;\n");
        Path svg = pasta.resolve("nao_existe").resolve("saida.svg");

        assertEquals(Main.USO_INCORRETO, executar(arquivo.toString(), "--svg", svg.toString()));

        assertTrue(texto(erros).startsWith("Não foi possível gravar " + svg), texto(erros));
        assertEquals("", texto(saida));
    }

    @Test
    void svgSobreOProprioProgramaSaiComDoisESemSobrescrever() throws IOException {
        Path arquivo = programa("forward 100;\n");
        Path mesmoArquivo = pasta.resolve(".").resolve(arquivo.getFileName());

        assertEquals(Main.USO_INCORRETO,
                executar(arquivo.toString(), "--svg", mesmoArquivo.toString()));

        assertTrue(texto(erros).startsWith("A saída do --svg não pode ser o próprio programa"),
                texto(erros));
        assertEquals("forward 100;\n", Files.readString(arquivo, StandardCharsets.UTF_8));
    }

    @Test
    void svgSobreUmaPastaSaiComDois() throws IOException {
        Path arquivo = programa("forward 100;\n");

        assertEquals(Main.USO_INCORRETO, executar(arquivo.toString(), "--svg", pasta.toString()));

        assertTrue(texto(erros).strip().endsWith("o destino é uma pasta."), texto(erros));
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
