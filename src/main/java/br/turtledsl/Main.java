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
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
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

    /**
     * Com a saída redirecionada, o Java no Windows grava na página de código ANSI, e os
     * acentos chegam quebrados a arquivos e a outros programas. Nesse caso a saída passa a
     * ser UTF-8. No terminal, a codificação escolhida pelo Java é mantida. O redirecionamento
     * é reconhecido por fluxo, quando a codificação dele é a ANSI do sistema.
     */
    private static PrintStream fluxo(PrintStream padrao, FileDescriptor destino, String propriedade) {
        String codificacao = System.getProperty(propriedade, "");
        boolean redirecionada = codificacao.equalsIgnoreCase(System.getProperty("native.encoding"));
        return redirecionada
                ? new PrintStream(new FileOutputStream(destino), true, StandardCharsets.UTF_8)
                : padrao;
    }

    /**
     * Encadeia as fases. Uma fase com erros impede as seguintes.
     *
     * @return o código de saída do processo
     */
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
        } catch (UnsupportedOperationException e) {
            // Provisório, até a semântica e o backend ficarem prontos. Qualquer outra
            // UnsupportedOperationException é defeito e precisa aparecer com a pilha.
            if (e.getMessage() == null || !e.getMessage().contains("ainda não implementad")) {
                throw e;
            }
            erros.println(e.getMessage() + ". O programa passou pelas análises léxica e "
                    + "sintática, mas não foi executado.");
            return ERRO_NO_PROGRAMA;
        }
        return SUCESSO;
    }

    private static int relatar(List<Erro> encontrados, PrintStream erros) {
        encontrados.forEach(erros::println);
        return ERRO_NO_PROGRAMA;
    }

    /** As opções podem vir em qualquer ordem, antes ou depois do arquivo. */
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
