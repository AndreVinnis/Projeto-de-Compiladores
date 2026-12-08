package br.turtledsl.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ImpressorAstTest {

    @Test
    void indentaOsFilhosEMostraAPosicao() {
        var fonte = """
                def float dobro(float x) { return x * 2; }
                if (!true) { a.pen up; } else { a.goto -1, 2.5; }
                for i in 1..3 { color "a\\nb"; }
                """;
        var programa = AnalisadorSintatico.analisar(fonte).programa().orElseThrow();

        assertEquals("""
                Programa
                  Definicao float dobro [1:1]
                    Parametro float x [1:17]
                    Bloco [1:26]
                      Retorno [1:28]
                        Binaria * [1:37]
                          Variavel x [1:35]
                          LiteralInt 2 [1:39]
                  Se [2:1]
                    condicao:
                      Unaria ! [2:5]
                        LiteralBool true [2:6]
                    entao:
                      Bloco [2:12]
                        Caneta levantada (alvo: a) [2:14]
                    senao:
                      Bloco [2:31]
                        IrPara (alvo: a) [2:33]
                          Unaria - [2:40]
                            LiteralInt 1 [2:41]
                          LiteralFloat 2.5 [2:44]
                  Para i [3:1]
                    inicio:
                      LiteralInt 1 [3:10]
                    fim:
                      LiteralInt 3 [3:13]
                    Bloco [3:15]
                      MudarCor [3:17]
                        LiteralString "a\\nb" [3:23]
                """, ImpressorAst.imprimir(programa));
    }

    @Test
    void imprimeOsDemaisNosEDevolveOsEscapes() {
        var fonte = """
                int n = f(1);
                n = 2;
                p();
                while (false) { pen down; }
                repeat 1 { forward 1; back 2; }
                fill "a\\"b\\\\c\\td" { turn 3; width 4; }
                """;
        var programa = AnalisadorSintatico.analisar(fonte).programa().orElseThrow();

        assertEquals("""
                Programa
                  Declaracao int n [1:1]
                    Chamada f [1:9]
                      LiteralInt 1 [1:11]
                  Atribuicao n [2:1]
                    LiteralInt 2 [2:5]
                  ChamadaComando [3:1]
                    Chamada p [3:1]
                  Enquanto [4:1]
                    LiteralBool false [4:8]
                    Bloco [4:15]
                      Caneta abaixada [4:17]
                  Repita [5:1]
                    LiteralInt 1 [5:8]
                    Bloco [5:10]
                      Mover frente [5:12]
                        LiteralInt 1 [5:20]
                      Mover tras [5:23]
                        LiteralInt 2 [5:28]
                  Preenchimento [6:1]
                    LiteralString "a\\"b\\\\c\\td" [6:6]
                    Bloco [6:19]
                      Girar [6:21]
                        LiteralInt 3 [6:26]
                      MudarEspessura [6:29]
                        LiteralInt 4 [6:35]
                """, ImpressorAst.imprimir(programa));
    }
}
