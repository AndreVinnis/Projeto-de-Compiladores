package br.turtledsl.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.turtledsl.errors.Erro;
import br.turtledsl.errors.Fase;
import br.turtledsl.semantic.AnalisadorSemantico;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Passa os programas de {@code examples/} pelo front-end. */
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
