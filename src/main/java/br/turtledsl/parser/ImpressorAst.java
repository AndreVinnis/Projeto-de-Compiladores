package br.turtledsl.parser;

import br.turtledsl.ast.Comando;
import br.turtledsl.ast.Expressao;
import br.turtledsl.ast.No;
import br.turtledsl.ast.Parametro;
import br.turtledsl.ast.Programa;

/**
 * Monta o texto indentado da AST, para a opção {@code --ast}. Cada linha de nó traz,
 * entre colchetes, a linha e a coluna.
 */
public final class ImpressorAst {

    private static final String RECUO = "  ";

    private final StringBuilder texto = new StringBuilder();

    private ImpressorAst() {
    }

    public static String imprimir(Programa programa) {
        var impressor = new ImpressorAst();
        impressor.linha(0, "Programa");
        programa.comandos().forEach(comando -> impressor.comando(comando, 1));
        return impressor.texto.toString();
    }

    private void comando(Comando comando, int nivel) {
        int dentro = nivel + 1;
        switch (comando) {
            case Comando.Definicao c -> {
                String retorno = c.retorno().map(tipo -> tipo.nome() + " ").orElse("");
                no(nivel, "Definicao " + retorno + c.nome(), c);
                c.parametros().forEach(parametro -> parametro(parametro, dentro));
                comando(c.corpo(), dentro);
            }
            case Comando.Declaracao c -> {
                no(nivel, "Declaracao " + c.tipo().nome() + " " + c.nome(), c);
                expressao(c.valor(), dentro);
            }
            case Comando.Atribuicao c -> {
                no(nivel, "Atribuicao " + c.nome(), c);
                expressao(c.valor(), dentro);
            }
            case Comando.ChamadaComando c -> {
                no(nivel, "ChamadaComando", c);
                expressao(c.chamada(), dentro);
            }
            case Comando.Retorno c -> {
                no(nivel, "Retorno", c);
                c.valor().ifPresent(valor -> expressao(valor, dentro));
            }
            case Comando.Se c -> {
                no(nivel, "Se", c);
                linha(dentro, "condicao:");
                expressao(c.condicao(), dentro + 1);
                linha(dentro, "entao:");
                comando(c.entao(), dentro + 1);
                c.senao().ifPresent(senao -> {
                    linha(dentro, "senao:");
                    comando(senao, dentro + 1);
                });
            }
            case Comando.Enquanto c -> {
                no(nivel, "Enquanto", c);
                expressao(c.condicao(), dentro);
                comando(c.corpo(), dentro);
            }
            case Comando.Repita c -> {
                no(nivel, "Repita", c);
                expressao(c.vezes(), dentro);
                comando(c.corpo(), dentro);
            }
            case Comando.Para c -> {
                no(nivel, "Para " + c.variavel(), c);
                linha(dentro, "inicio:");
                expressao(c.inicio(), dentro + 1);
                linha(dentro, "fim:");
                expressao(c.fim(), dentro + 1);
                comando(c.corpo(), dentro);
            }
            case Comando.Bloco c -> {
                no(nivel, "Bloco", c);
                c.comandos().forEach(filho -> comando(filho, dentro));
            }
            case Comando.Preenchimento c -> {
                no(nivel, "Preenchimento", c);
                expressao(c.cor(), dentro);
                comando(c.corpo(), dentro);
            }
            case Comando.Mover c -> {
                String sentido = c.sentido() == Comando.Sentido.FRENTE ? "frente" : "tras";
                no(nivel, "Mover " + sentido + alvo(c), c);
                expressao(c.distancia(), dentro);
            }
            case Comando.Girar c -> {
                no(nivel, "Girar" + alvo(c), c);
                expressao(c.graus(), dentro);
            }
            case Comando.Caneta c ->
                    no(nivel, "Caneta " + (c.abaixada() ? "abaixada" : "levantada") + alvo(c), c);
            case Comando.MudarCor c -> {
                no(nivel, "MudarCor" + alvo(c), c);
                expressao(c.cor(), dentro);
            }
            case Comando.MudarEspessura c -> {
                no(nivel, "MudarEspessura" + alvo(c), c);
                expressao(c.espessura(), dentro);
            }
            case Comando.IrPara c -> {
                no(nivel, "IrPara" + alvo(c), c);
                expressao(c.x(), dentro);
                expressao(c.y(), dentro);
            }
        }
    }

    private void expressao(Expressao expressao, int nivel) {
        int dentro = nivel + 1;
        switch (expressao) {
            case Expressao.LiteralInt e -> no(nivel, "LiteralInt " + e.valor(), e);
            case Expressao.LiteralFloat e -> no(nivel, "LiteralFloat " + e.valor(), e);
            case Expressao.LiteralString e -> no(nivel, "LiteralString " + entreAspas(e.valor()), e);
            case Expressao.LiteralBool e -> no(nivel, "LiteralBool " + e.valor(), e);
            case Expressao.Variavel e -> no(nivel, "Variavel " + e.nome(), e);
            case Expressao.Chamada e -> {
                no(nivel, "Chamada " + e.nome(), e);
                e.argumentos().forEach(argumento -> expressao(argumento, dentro));
            }
            case Expressao.Unaria e -> {
                no(nivel, "Unaria " + e.operador().simbolo(), e);
                expressao(e.operando(), dentro);
            }
            case Expressao.Binaria e -> {
                no(nivel, "Binaria " + e.operador().simbolo(), e);
                expressao(e.esquerda(), dentro);
                expressao(e.direita(), dentro);
            }
        }
    }

    private void parametro(Parametro parametro, int nivel) {
        no(nivel, "Parametro " + parametro.tipo().nome() + " " + parametro.nome(), parametro);
    }

    private void no(int nivel, String descricao, No no) {
        linha(nivel, "%s [%d:%d]".formatted(
                descricao, no.posicao().linha(), no.posicao().coluna()));
    }

    private void linha(int nivel, String conteudo) {
        texto.append(RECUO.repeat(nivel)).append(conteudo).append('\n');
    }

    private static String alvo(Comando.ComandoTartaruga comando) {
        return comando.alvo().map(variavel -> " (alvo: " + variavel.nome() + ")").orElse("");
    }

    /** Devolve os escapes ao texto, para o nó continuar em uma linha só. */
    private static String entreAspas(String valor) {
        return "\"" + valor.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\t", "\\t") + "\"";
    }
}
