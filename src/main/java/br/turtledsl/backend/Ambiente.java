package br.turtledsl.backend;

import br.turtledsl.ast.Posicao;
import br.turtledsl.errors.ErroExecucaoException;
import br.turtledsl.lang.Tipo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pilha de escopos das variáveis em tempo de execução. */
final class Ambiente {

    record Variavel(Tipo tipo, Object valor) {
    }

    private record Chamada(int inicioEscopos, Set<String> globaisVisiveis) {
    }

    private final List<Map<String, Variavel>> escopos = new ArrayList<>();
    private final List<Chamada> chamadas = new ArrayList<>();

    Ambiente() {
        escopos.add(new HashMap<>());
    }

    void abrirEscopo() {
        escopos.add(new HashMap<>());
    }

    void fecharEscopo() {
        escopos.remove(escopos.size() - 1);
    }

    void abrirChamada(Set<String> globaisVisiveis) {
        chamadas.add(new Chamada(escopos.size(), globaisVisiveis));
        abrirEscopo();
    }

    void fecharChamada() {
        Chamada chamada = chamadas.remove(chamadas.size() - 1);
        while (escopos.size() > chamada.inicioEscopos()) {
            fecharEscopo();
        }
    }

    void declarar(String nome, Tipo tipo, Object valor, Posicao posicao) {
        Map<String, Variavel> atual = escopos.get(escopos.size() - 1);
        if (atual.putIfAbsent(nome, new Variavel(tipo, valor)) != null) {
            throw new ErroExecucaoException(posicao,
                    "variável '%s' já declarada neste escopo".formatted(nome));
        }
    }

    Variavel buscar(String nome, Posicao posicao) {
        int inicio = chamadas.isEmpty() ? 0
                : chamadas.get(chamadas.size() - 1).inicioEscopos();
        for (int i = escopos.size() - 1; i >= inicio; i--) {
            Variavel variavel = escopos.get(i).get(nome);
            if (variavel != null) {
                return variavel;
            }
        }
        Variavel global = escopos.get(0).get(nome);
        if (global != null && (chamadas.isEmpty()
                || chamadas.get(chamadas.size() - 1).globaisVisiveis().contains(nome))) {
            return global;
        }
        throw new ErroExecucaoException(posicao, "variável '%s' não declarada".formatted(nome));
    }

    void atribuir(String nome, Object valor, Posicao posicao) {
        int inicio = chamadas.isEmpty() ? 0
                : chamadas.get(chamadas.size() - 1).inicioEscopos();
        for (int i = escopos.size() - 1; i >= inicio; i--) {
            Map<String, Variavel> escopo = escopos.get(i);
            Variavel variavel = escopo.get(nome);
            if (variavel != null) {
                escopo.put(nome, new Variavel(variavel.tipo(), valor));
                return;
            }
        }
        Variavel global = escopos.get(0).get(nome);
        if (global != null && (chamadas.isEmpty()
                || chamadas.get(chamadas.size() - 1).globaisVisiveis().contains(nome))) {
            escopos.get(0).put(nome, new Variavel(global.tipo(), valor));
            return;
        }
        throw new ErroExecucaoException(posicao, "variável '%s' não declarada".formatted(nome));
    }

    Map<String, Variavel> globais() {
        return Map.copyOf(escopos.get(0));
    }
}
