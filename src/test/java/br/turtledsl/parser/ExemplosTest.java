package br.turtledsl.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.turtledsl.errors.Erro;
import br.turtledsl.errors.ErroExecucaoException;
import br.turtledsl.errors.Fase;
import br.turtledsl.backend.Interpretador;
import br.turtledsl.semantic.AnalisadorSemantico;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Passa os programas de {@code examples/} pelas fases; os válidos são exportados em SVG. */
class ExemplosTest {

    static Stream<Path> validos() {
        return programasEm("examples/validos");
    }

    static Stream<Path> lexicos() {
        return programasEm("examples/invalidos/lexicos");
    }

    static Stream<Path> sintaticos() {
        return programasEm("examples/invalidos/sintaticos");
    }

    static Stream<Path> semanticos() {
        return programasEm("examples/invalidos/semanticos");
    }

    static Stream<Path> execucao() {
        return programasEm("examples/invalidos/execucao");
    }

    @ParameterizedTest
    @MethodSource("validos")
    void programaValidoProduzAst(Path arquivo) throws IOException {
        var resultado = AnalisadorSintatico.analisar(Files.readString(arquivo));

        assertEquals(List.of(), resultado.erros());
        var programa = resultado.programa().orElseThrow();
        assertFalse(programa.comandos().isEmpty());
        assertTrue(ImpressorAst.imprimir(programa).startsWith("Programa\n"));
    }

    @ParameterizedTest
    @MethodSource("validos")
    void programaValidoPassaPelaSemantica(Path arquivo) throws IOException {
        var programa = AnalisadorSintatico.analisar(Files.readString(arquivo)).programa().orElseThrow();

        assertEquals(List.of(), new AnalisadorSemantico().analisar(programa));
    }

    @ParameterizedTest
    @MethodSource("validos")
    void programaValidoExportaSvg(Path arquivo, @TempDir Path pasta) throws IOException {
        var programa = AnalisadorSintatico.analisar(Files.readString(arquivo)).programa().orElseThrow();
        Path svg = pasta.resolve("saida.svg");

        new Interpretador().executar(programa, Optional.of(svg));

        String conteudo = Files.readString(svg);
        assertTrue(conteudo.contains("<line "), conteudo);
        assertTrue(conteudo.endsWith("</svg>\n"), conteudo);
    }

    @ParameterizedTest
    @MethodSource("lexicos")
    void programaComErroLexicoERejeitado(Path arquivo) throws IOException {
        rejeitadoNaFase(arquivo, Fase.LEXICA);
    }

    @ParameterizedTest
    @MethodSource("sintaticos")
    void programaComErroSintaticoERejeitado(Path arquivo) throws IOException {
        rejeitadoNaFase(arquivo, Fase.SINTATICA);
    }

    @ParameterizedTest
    @MethodSource("semanticos")
    void programaComErroSemanticoERejeitado(Path arquivo) throws IOException {
        var analise = AnalisadorSintatico.analisar(Files.readString(arquivo));
        assertEquals(List.of(), analise.erros(), "deveria passar pelo front-end: " + arquivo);

        var erros = new AnalisadorSemantico().analisar(analise.programa().orElseThrow());

        // Cada exemplo isola um erro, então outro erro indica que ele falha por motivo diverso.
        assertEquals(1, erros.size(), erros::toString);
        assertEquals(Fase.SEMANTICA, erros.get(0).fase());
    }

    @ParameterizedTest
    @MethodSource("execucao")
    void programaComErroDeExecucaoFalhaNaFaseCorretaSemInterface(Path arquivo)
            throws IOException {
        var analise = AnalisadorSintatico.analisar(Files.readString(arquivo));
        assertEquals(List.of(), analise.erros(), "deveria passar pela sintaxe: " + arquivo);
        var programa = analise.programa().orElseThrow();
        assertEquals(List.of(), new AnalisadorSemantico().analisar(programa),
                "deveria passar pela semântica: " + arquivo);

        ErroExecucaoException erro = org.junit.jupiter.api.Assertions.assertThrows(
                ErroExecucaoException.class,
                () -> new Interpretador().interpretar(programa));

        assertEquals(Fase.EXECUCAO, erro.erro().fase());
        assertTrue(erro.erro().posicao().linha() > 0);
        assertTrue(erro.erro().posicao().coluna() > 0);
    }

    private static void rejeitadoNaFase(Path arquivo, Fase fase) throws IOException {
        var erros = analisar(arquivo);

        assertFalse(erros.isEmpty(), "nenhum erro em " + arquivo);
        assertTrue(erros.stream().allMatch(erro -> erro.fase() == fase), erros::toString);
    }

    private static List<Erro> analisar(Path arquivo) throws IOException {
        return AnalisadorSintatico.analisar(Files.readString(arquivo)).erros();
    }

    private static Stream<Path> programasEm(String pasta) {
        try (var arquivos = Files.list(Path.of(pasta))) {
            return arquivos.filter(arquivo -> arquivo.toString().endsWith(".tdl"))
                    .sorted()
                    .toList()
                    .stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
