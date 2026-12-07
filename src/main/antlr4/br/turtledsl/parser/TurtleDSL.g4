grammar TurtleDSL;

// Stub mínimo para validar o build.
// A gramática completa está descrita em EBNF no README.md.
program : EOF ;

// Sem ao menos uma regra léxica, o ANTLR não gera o TurtleDSLLexer.
WS : [ \t\r\n]+ -> skip ;
