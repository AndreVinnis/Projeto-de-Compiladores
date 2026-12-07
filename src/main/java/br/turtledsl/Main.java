package br.turtledsl;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

/** Ponto de entrada do interpretador TurtleDSL. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: java -jar turtledsl.jar programa.tdl");
            System.exit(2);
        }

        Path arquivo = Path.of(args[0]);
        try {
            Files.readString(arquivo, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            System.err.println("Arquivo não encontrado: " + arquivo);
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Não foi possível ler " + arquivo + ": " + e);
            System.exit(1);
        }

        System.out.println("ainda não implementado");
    }
}
