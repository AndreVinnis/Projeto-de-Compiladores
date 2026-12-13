package br.turtledsl;

import br.turtledsl.ast.Programa;
import br.turtledsl.backend.Interpretador;
import br.turtledsl.errors.Erro;
import br.turtledsl.errors.ErroExecucaoException;
import br.turtledsl.parser.AnalisadorSintatico;
import br.turtledsl.parser.ImpressorAst;
import br.turtledsl.semantic.AnalisadorSemantico;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Ponto de entrada do interpretador TurtleDSL. */
public final class Main {

    static final int SUCESSO = 0;
    static final int ERRO_NO_PROGRAMA = 1;
    static final int USO_INCORRETO = 2;

    private static final String USO =
            "Uso: java -jar turtledsl.jar programa.tdl [--ast] [--svg saida.svg]";

    private Main() {
    }

    private record Argumentos(Path arquivo, boolean imprimirAst, Optional<Path> saidaSvg) {
    }

    /** Linha de comando que não segue o formato de {@link #USO}. */
    private static final class UsoIncorretoException extends Exception {

        private static final long serialVersionUID = 1L;

        UsoIncorretoException(String mensagem) {
            super(mensagem);
        }
    }

    public static void main(String[] args) {
        int codigo = executar(args,
                fluxo(System.out, FileDescriptor.out, "stdout.encoding"),
                fluxo(System.err, FileDescriptor.err, "stderr.encoding"));
        // No sucesso o método apenas retorna: System.exit fecharia a janela do desenho.
        if (codigo != SUCESSO) {
            System.exit(codigo);
        }
    }

    /** Com a saída redirecionada, o Java no Windows usa a página ANSI e quebra acentos: nesse caso grava em UTF-8. */
    private static PrintStream fluxo(PrintStream padrao, FileDescriptor destino, String propriedade) {
        String codificacao = System.getProperty(propriedade, "");
        boolean redirecionada = codificacao.equalsIgnoreCase(System.getProperty("native.encoding"));
        return redirecionada
                ? new PrintStream(new FileOutputStream(destino), true, StandardCharsets.UTF_8)
                : padrao;
    }

    /** Encadeia as fases (uma com erros impede as seguintes) e devolve o código de saída. */
    static int executar(String[] args, PrintStream saida, PrintStream erros) {
        Argumentos argumentos;
        try {
            argumentos = interpretarArgumentos(args);
        } catch (UsoIncorretoException e) {
            erros.println(e.getMessage());
            erros.println(USO);
            return USO_INCORRETO;
        }

        String fonte;
        try {
            fonte = Files.readString(argumentos.arquivo(), StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            erros.println("Arquivo não encontrado: " + argumentos.arquivo());
            return USO_INCORRETO;
        } catch (CharacterCodingException e) {
            erros.println("O arquivo não está em UTF-8: " + argumentos.arquivo());
            return USO_INCORRETO;
        } catch (IOException e) {
            erros.println("Não foi possível ler " + argumentos.arquivo() + ": " + e);
            return USO_INCORRETO;
        }

        if (argumentos.saidaSvg().filter(svg -> mesmoArquivo(svg, argumentos.arquivo())).isPresent()) {
            erros.println("A saída do --svg não pode ser o próprio programa: " + argumentos.arquivo());
            return USO_INCORRETO;
        }

        var analise = AnalisadorSintatico.analisar(fonte);
        if (analise.programa().isEmpty()) {
            return relatar(analise.erros(), erros);
        }
        Programa programa = analise.programa().get();

        if (argumentos.imprimirAst()) {
            saida.print(ImpressorAst.imprimir(programa));
            saida.flush();
        }

        try {
            List<Erro> errosSemanticos = new AnalisadorSemantico().analisar(programa);
            if (!errosSemanticos.isEmpty()) {
                return relatar(errosSemanticos, erros);
            }
            new Interpretador().executar(programa, argumentos.saidaSvg());
        } catch (ErroExecucaoException e) {
            return relatar(List.of(e.erro()), erros);
        } catch (UncheckedIOException e) {
            erros.println(falhaAoGravar(argumentos.saidaSvg().orElseThrow(), e.getCause()));
            return USO_INCORRETO;
        }
        return SUCESSO;
    }

    private static boolean mesmoArquivo(Path destino, Path programa) {
        try {
            return Files.exists(destino) && Files.isSameFile(destino, programa);
        } catch (IOException e) {
            // Destino que não pode ser consultado: a gravação relata o problema.
            return false;
        }
    }

    private static String falhaAoGravar(Path destino, IOException causa) {
        // No Windows, gravar sobre uma pasta chega como AccessDeniedException.
        if (Files.isDirectory(destino)) {
            return "Não foi possível gravar " + destino + ": o destino é uma pasta.";
        }
        if (causa instanceof NoSuchFileException) {
            return "Não foi possível gravar " + destino + ": a pasta de destino não existe.";
        }
        if (causa instanceof AccessDeniedException) {
            return "Sem permissão para gravar " + destino + ".";
        }
        return "Não foi possível gravar " + destino + ": " + causa;
    }

    private static int relatar(List<Erro> encontrados, PrintStream erros) {
        encontrados.forEach(erros::println);
        return ERRO_NO_PROGRAMA;
    }

    private static Argumentos interpretarArgumentos(String[] args) throws UsoIncorretoException {
        Path arquivo = null;
        boolean imprimirAst = false;
        Path saidaSvg = null;

        for (int i = 0; i < args.length; i++) {
            String argumento = args[i];
            if (argumento.equals("--ast")) {
                imprimirAst = true;
            } else if (argumento.equals("--svg")) {
                if (saidaSvg != null) {
                    throw new UsoIncorretoException("A opção --svg foi informada mais de uma vez.");
                }
                if (i + 1 == args.length || args[i + 1].startsWith("--")) {
                    throw new UsoIncorretoException("A opção --svg exige o nome do arquivo de saída.");
                }
                saidaSvg = caminho(args[++i]);
            } else if (argumento.startsWith("--")) {
                throw new UsoIncorretoException("Opção desconhecida: " + argumento);
            } else if (arquivo != null) {
                throw new UsoIncorretoException("Informe apenas um programa.");
            } else {
                arquivo = caminho(argumento);
            }
        }

        if (arquivo == null) {
            throw new UsoIncorretoException("Nenhum programa informado.");
        }
        return new Argumentos(arquivo, imprimirAst, Optional.ofNullable(saidaSvg));
    }

    private static Path caminho(String texto) throws UsoIncorretoException {
        try {
            return Path.of(texto);
        } catch (InvalidPathException e) {
            throw new UsoIncorretoException("Caminho inválido: " + texto);
        }
    }
}
