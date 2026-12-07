grammar TurtleDSL;

// Segue a EBNF da seção 4 do README.md. Ao mudar uma, mude a outra.

// ---------------------------------------------------------------- estrutura

programa : item* EOF ;

item
    : definicao
    | comando
    ;

definicao  : 'def' tipo? IDENT '(' parametros? ')' bloco ;
parametros : parametro (',' parametro)* ;
parametro  : tipo IDENT ;
tipo       : 'int' | 'float' | 'string' | 'bool' | 'color' | 'turtle' ;

// ---------------------------------------------------------------- comandos

bloco : '{' comando* '}' ;

comando
    : tipo IDENT '=' expressao ';'                          # declaracao
    | IDENT '=' expressao ';'                               # atribuicao
    | chamada ';'                                           # chamadaComando
    | 'if' '(' expressao ')' bloco ('else' bloco)?          # se
    | 'while' '(' expressao ')' bloco                       # enquanto
    | 'repeat' expressao bloco                              # repita
    | 'for' IDENT 'in' expressao '..' expressao bloco       # para
    | 'return' expressao? ';'                               # retorno
    | (IDENT '.')? acao ';'                                 # comandoTartaruga
    | 'fill' expressao bloco                                # preenchimento
    | bloco                                                 # blocoComando
    ;

acao
    : 'forward' expressao                                   # avancar
    | 'back' expressao                                      # recuar
    | 'turn' expressao                                      # girar
    | 'pen' estado=('up' | 'down')                          # caneta
    | 'color' expressao                                     # mudarCor
    | 'width' expressao                                     # mudarEspessura
    | 'goto' expressao ',' expressao                        # irPara
    ;

// ---------------------------------------------------------------- expressões
// A ordem das alternativas define a precedência: a primeira liga mais forte.

expressao
    : operador=('-' | '!') expressao                              # unaria
    | expressao operador=('*' | '/' | '%') expressao              # binaria
    | expressao operador=('+' | '-') expressao                    # binaria
    | expressao operador=('<' | '<=' | '>' | '>=') expressao      # binaria
    | expressao operador=('==' | '!=') expressao                  # binaria
    | expressao operador='&&' expressao                           # binaria
    | expressao operador='||' expressao                           # binaria
    | primaria                                                    # simples
    ;

primaria
    : INT_LIT                                               # literalInt
    | FLOAT_LIT                                             # literalFloat
    | STRING_LIT                                            # literalString
    | valor=('true' | 'false')                              # literalBool
    | chamada                                               # chamadaExpressao
    | IDENT                                                 # variavel
    | '(' expressao ')'                                     # agrupada
    ;

chamada    : IDENT '(' argumentos? ')' ;
argumentos : expressao (',' expressao)* ;

// ---------------------------------------------------------------- léxico
// As palavras reservadas são os literais acima e têm prioridade sobre IDENT.

IDENT      : [a-zA-Z_] [a-zA-Z0-9_]* ;
FLOAT_LIT  : [0-9]+ '.' [0-9]+ ;
INT_LIT    : [0-9]+ ;
STRING_LIT : '"' (~["\\\r\n] | '\\' ["\\nt])* '"' ;

COMENTARIO : '//' ~[\r\n]* -> skip ;
ESPACO     : [ \t\r\n]+ -> skip ;

// Os tokens abaixo só existem para que o erro léxico tenha uma mensagem precisa.
STRING_ESCAPE_INVALIDO : '"' (~["\\\r\n] | '\\' ~[\r\n])* '"' ;
STRING_ABERTA          : '"' (~["\\\r\n] | '\\' ~[\r\n])* '\\'? ;
CARACTERE_INVALIDO     : . ;
