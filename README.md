# TurtleDSL

Linguagem de desenho com tartaruga, inspirada no Logo, com interpretador escrito em Java. Projeto final da disciplina de Compiladores.

**Equipe:** André Vinícius Barros Macambira, Myllena de Sousa Medeiros e Rafael Soares Felix.

> **Estado atual:** completo. Todas as fases — análise léxica, sintática, semântica e interpretação — estão integradas à linha de comando, com exibição do desenho em janela Swing, exportação para SVG (`--svg`) e impressão da AST (`--ast`). Veja o [status do desenvolvimento](#10-status-do-desenvolvimento).

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Recursos da linguagem](#2-recursos-da-linguagem)
3. [Como o compilador funciona](#3-como-o-compilador-funciona)
4. [Gramática](#4-gramática)
5. [Sistema de tipos e regras semânticas](#5-sistema-de-tipos-e-regras-semânticas)
6. [Mensagens de erro](#6-mensagens-de-erro)
7. [Estrutura do projeto](#7-estrutura-do-projeto)
8. [Pré-requisitos e como rodar](#8-pré-requisitos-e-como-rodar)
9. [Casos de teste](#9-casos-de-teste)
10. [Status do desenvolvimento](#10-status-do-desenvolvimento)

## 1. Visão geral

A TurtleDSL é uma linguagem de domínio específico (DSL) para **desenhar por meio de código**. O programa controla uma "tartaruga" que possui posição, direção e uma caneta. À medida que ela se move com a caneta abaixada, deixa um traço, e o conjunto desses traços forma o desenho exibido na tela.

A ideia vem do Logo, linguagem criada para o ensino de programação e conhecida justamente pelos gráficos de tartaruga. Essa abordagem torna visível o efeito de cada instrução, de modo que conceitos como repetição, variáveis e recursão passam a ter uma consequência que se enxerga. Descrever uma figura geométrica ou um fractal ponto a ponto seria trabalhoso, ao passo que descrevê-lo como uma sequência de movimentos exige poucas linhas.

O programa abaixo desenha uma estrela amarela de cinco pontas.

```
// estrela.tdl
color "orange";
width 3;

fill "yellow" {
    repeat 5 {
        forward 100;
        turn 144;
    }
}
```

Os programas são gravados em arquivos com extensão `.tdl`.

## 2. Recursos da linguagem

### Tipos

| Tipo     | Representa                      | Exemplo                            |
|----------|---------------------------------|------------------------------------|
| `int`    | número inteiro                  | `int lados = 6;`                   |
| `float`  | número real                     | `float passo = 2.5;`               |
| `string` | texto                           | `string nome = "Turtle" + "DSL";`  |
| `bool`   | verdadeiro ou falso             | `bool grande = passo > 10;`        |
| `color`  | cor                             | `color c = rgb(255, 136, 0);`      |
| `turtle` | referência a uma tartaruga      | `turtle a = new_turtle(0, 0);`     |

Toda variável é declarada com tipo e valor inicial. Depois disso, pode receber novos valores por atribuição.

```
int x = 10;
x = x + 1;
float y = x;    // int é promovido para float
```

Uma cor pode ser escrita como um nome conhecido, no formato hexadecimal `#RRGGBB` ou por meio de `rgb(r, g, b)`, com componentes inteiros de 0 a 255.

```
color a = "red";
color b = "#FF8800";
color c = rgb(0, 128, 255);
```

Os nomes de cor reconhecidos são `black`, `white`, `red`, `green`, `blue`, `yellow`, `orange`, `purple`, `pink`, `brown`, `gray`, `cyan` e `magenta`. Os nomes são escritos em minúsculas e têm os mesmos valores das cores homônimas do CSS.

### Estruturas de controle

As chaves são obrigatórias em todas as estruturas, e cada bloco `{ }` cria um escopo novo. Comentários de linha começam com `//`.

**Condicional**

```
if (x > 5) {
    color "red";
} else {
    color "blue";
}
```

**`while`**, que repete enquanto a condição for verdadeira.

```
float lado = 10;
while (lado < 100) {
    forward lado;
    turn 90;
    lado = lado + 5;
}
```

**`repeat`**, que executa o bloco um número fixo de vezes. A quantidade é uma expressão `int`, avaliada uma única vez.

```
repeat 4 {
    forward 50;
    turn 90;
}
```

**`for`**, que percorre um intervalo de inteiros **incluindo as duas extremidades**. A variável de controle é um `int` que existe somente dentro do laço. Se o início for maior que o fim, o bloco não é executado.

```
for i in 1..36 {
    forward i * 3;
    turn 90;
}
```

### Procedimentos, funções e recursão

Um **procedimento** é declarado com `def nome(...)` e não devolve valor. Uma **função** traz o tipo de retorno antes do nome, em `def tipo nome(...)`. Ambos aceitam parâmetros tipados e podem chamar a si mesmos.

```
def arvore(float tam, int nivel) {
    if (nivel == 0) { return; }
    forward tam;
    turn -30; arvore(tam * 0.7, nivel - 1);
    turn 60;  arvore(tam * 0.7, nivel - 1);
    turn -30;
    back tam;
}

def float dobro(float x) { return x * 2; }

arvore(dobro(40), 6);
```

### Comandos do domínio

| Comando    | Parâmetros                | Efeito                                                        |
|------------|---------------------------|---------------------------------------------------------------|
| `forward`  | `n` (`int` ou `float`)    | avança `n` unidades na direção atual                          |
| `back`     | `n` (`int` ou `float`)    | recua `n` unidades, sem mudar a direção                       |
| `turn`     | `g` (`int` ou `float`)    | gira `g` graus, no sentido horário quando `g` é positivo      |
| `pen up`   | nenhum                    | levanta a caneta, e os movimentos deixam de desenhar          |
| `pen down` | nenhum                    | abaixa a caneta, e os movimentos voltam a desenhar            |
| `color`    | `c` (`color`)             | muda a cor do traço                                           |
| `width`    | `n` (`int` ou `float`)    | muda a espessura do traço, que deve ser maior que zero        |
| `goto`     | `x, y` (`int` ou `float`) | move até o ponto, desenhando se a caneta estiver abaixada     |

```
width 2;
forward 100;
turn 90;
pen up;
goto -50, 20;
pen down;
back 30;
```

**Sistema de coordenadas.** A origem `(0, 0)` fica no centro da janela, com `x` crescendo para a direita e `y` para cima. A tartaruga padrão começa na origem, apontando para cima (direção `0`), com a caneta abaixada, cor preta e espessura `1`.

### Preenchimento com `fill`

O comando `fill` recebe uma cor e um bloco. A área delimitada pelo caminho que a tartaruga padrão percorre dentro do bloco é preenchida com essa cor.

```
fill "yellow" {
    repeat 5 {
        forward 100;
        turn 144;
    }
}
```

O caminho inclui a posição inicial e cada posição alcançada, mesmo com a caneta levantada ou durante uma chamada de função. Em blocos aninhados, cada `fill` coleta o caminho da tartaruga padrão. A área é mantida na ordem do desenho correspondente ao início do bloco, antes dos traços produzidos dentro dele, para que o preenchimento não os cubra.

### Múltiplas tartarugas

A função `new_turtle(x, y)` cria uma tartaruga na posição indicada. Os comandos do domínio prefixados pelo nome da variável atuam sobre ela, enquanto os comandos sem prefixo atuam sobre a tartaruga padrão.

```
turtle a = new_turtle(0, 0);
a.color "blue";
a.forward 50;
a.turn 45;

forward 80;     // tartaruga padrão
```

As tartarugas criadas começam com o mesmo estado inicial da padrão, exceto pela posição.

### Funções embutidas

| Função             | Retorno  | Descrição                                          | Exemplo                       |
|--------------------|----------|----------------------------------------------------|-------------------------------|
| `sin(g)`           | `float`  | seno de um ângulo em graus                         | `float s = sin(30);`          |
| `cos(g)`           | `float`  | cosseno de um ângulo em graus                      | `float k = cos(60);`          |
| `sqrt(n)`          | `float`  | raiz quadrada                                      | `float d = sqrt(2);`          |
| `random(a, b)`     | ver nota | número aleatório entre `a` e `b`                   | `int dado = random(1, 6);`    |
| `posx()`           | `float`  | coordenada `x` da tartaruga padrão                 | `float px = posx();`          |
| `posy()`           | `float`  | coordenada `y` da tartaruga padrão                 | `float py = posy();`          |
| `heading()`        | `float`  | direção da tartaruga padrão, em graus              | `float h = heading();`        |
| `rgb(r, g, b)`     | `color`  | cor a partir de três componentes de 0 a 255        | `color v = rgb(0, 200, 0);`   |
| `new_turtle(x, y)` | `turtle` | cria uma tartaruga na posição `(x, y)`             | `turtle b = new_turtle(9, 9);`|

**Nota sobre funções embutidas.** Com dois argumentos `int`, `random(a, b)` devolve um `int` no intervalo `[a, b]`. Se algum argumento for `float`, devolve um `float` no intervalo `[a, b)`. Em ambos os casos, `a > b` é erro de execução. `heading()` é normalizado para o intervalo `[0, 360)`.

## 3. Como o compilador funciona

O código-fonte passa por quatro fases em sequência, e cada uma consome o produto da anterior.

```
  programa.tdl (código-fonte)
          |
          v
  +--------------------+
  | 1. Análise léxica  |  --> erros léxicos
  +--------------------+
          | tokens
          v
  +----------------------+
  | 2. Análise sintática |  --> erros sintáticos
  +----------------------+
          | parse tree --> AST
          v
  +----------------------+
  | 3. Análise semântica |  --> erros semânticos
  +----------------------+
          | AST verificada
          v
  +--------------------+
  | 4. Interpretação   |  --> erros de execução
  +--------------------+
          |
          v
   desenho (janela Swing)
```

### Fase 1: análise léxica

O analisador léxico, gerado pelo ANTLR, agrupa os caracteres do arquivo em *tokens* (palavras reservadas, identificadores, literais e símbolos), descartando espaços e comentários. Nesta fase são detectados caracteres que não pertencem à linguagem, strings não terminadas, escapes desconhecidos, números grandes demais e números reais com mais de 5 casas decimais, sempre com a indicação da linha e da coluna. Todos os erros léxicos do arquivo são reportados de uma vez.

### Fase 2: análise sintática

O analisador sintático, também gerado pelo ANTLR, verifica se a sequência de tokens respeita a gramática e produz a *parse tree*. Em seguida, um *visitor* a converte em uma árvore sintática abstrata (AST), que conserva apenas o que é relevante para as fases seguintes. São exemplos de erros desta fase um `;` esquecido, uma chave sem par ou um comando incompleto.

### Fase 3: análise semântica

Um programa pode estar gramaticalmente correto e ainda assim não fazer sentido, como ao usar uma variável que nunca foi declarada. Por essa razão, a AST é percorrida com o apoio de uma tabela de símbolos organizada em escopos, na qual se conferem declarações, tipos, chamadas e retornos. A lista completa está na [seção 5](#erros-semânticos-detectados).

### Fase 4: interpretação

O backend é um interpretador que percorre a AST verificada, executa cada instrução, mantém o estado das tartarugas e desenha o resultado em uma janela Swing. Alguns problemas só podem ser conhecidos durante a execução, como divisão por zero, raiz de número negativo, componente de `rgb` fora do intervalo de 0 a 255 ou espessura menor ou igual a zero.

Quando uma fase encontra erros, as fases seguintes não são executadas.

## 4. Gramática

### EBNF

Na notação abaixo, `{ x }` indica zero ou mais repetições, `[ x ]` indica um trecho opcional, `|` separa alternativas, os parênteses agrupam e os terminais aparecem entre aspas. Nomes em maiúsculas são tokens, descritos nas [regras léxicas](#regras-léxicas).

```ebnf
programa        = { definicao | comando } , EOF ;

(* ---------- definições ---------- *)
definicao       = "def" , [ tipo ] , IDENT , "(" , [ parametros ] , ")" , bloco ;
parametros      = parametro , { "," , parametro } ;
parametro       = tipo , IDENT ;
tipo            = "int" | "float" | "string" | "bool" | "color" | "turtle" ;

(* ---------- comandos ---------- *)
bloco           = "{" , { comando } , "}" ;

comando         = declaracao
                | atribuicao
                | chamada_comando
                | condicional
                | laco_while
                | laco_repeat
                | laco_for
                | retorno
                | cmd_tartaruga
                | preenchimento
                | bloco ;

declaracao      = tipo , IDENT , "=" , expressao , ";" ;
atribuicao      = IDENT , "=" , expressao , ";" ;
chamada_comando = chamada , ";" ;

condicional     = "if" , "(" , expressao , ")" , bloco , [ "else" , bloco ] ;
laco_while      = "while" , "(" , expressao , ")" , bloco ;
laco_repeat     = "repeat" , expressao , bloco ;
laco_for        = "for" , IDENT , "in" , expressao , ".." , expressao , bloco ;
retorno         = "return" , [ expressao ] , ";" ;

(* ---------- comandos do domínio ---------- *)
cmd_tartaruga   = [ IDENT , "." ] , acao , ";" ;
acao            = "forward" , expressao
                | "back" , expressao
                | "turn" , expressao
                | "pen" , ( "up" | "down" )
                | "color" , expressao
                | "width" , expressao
                | "goto" , expressao , "," , expressao ;
preenchimento   = "fill" , expressao , bloco ;

(* ---------- expressões, da menor para a maior precedência ---------- *)
expressao       = expr_ou ;
expr_ou         = expr_e , { "||" , expr_e } ;
expr_e          = expr_igualdade , { "&&" , expr_igualdade } ;
expr_igualdade  = expr_relacional , { ( "==" | "!=" ) , expr_relacional } ;
expr_relacional = expr_aditiva , { ( "<" | "<=" | ">" | ">=" ) , expr_aditiva } ;
expr_aditiva    = expr_mult , { ( "+" | "-" ) , expr_mult } ;
expr_mult       = expr_unaria , { ( "*" | "/" | "%" ) , expr_unaria } ;
expr_unaria     = ( "-" | "!" ) , expr_unaria
                | primaria ;
primaria        = INT_LIT
                | FLOAT_LIT
                | STRING_LIT
                | "true"
                | "false"
                | chamada
                | IDENT
                | "(" , expressao , ")" ;

chamada         = IDENT , "(" , [ argumentos ] , ")" ;
argumentos      = expressao , { "," , expressao } ;
```

A palavra `color` tem dois papéis, o de tipo e o de comando. Não há ambiguidade porque toda declaração exige um valor inicial. Assim, `color c = "red";` declara a variável `c`, ao passo que `color c;` muda a cor do traço para o valor de `c`.

As definições com `def` só podem aparecer no nível mais externo do programa. As funções embutidas não são palavras reservadas e seguem a sintaxe de uma `chamada` comum.

### Precedência de operadores

| Nível       | Operadores            | Descrição              | Associatividade |
|-------------|-----------------------|------------------------|-----------------|
| 1 (menor)   | `\|\|`                | ou lógico              | à esquerda      |
| 2           | `&&`                  | e lógico               | à esquerda      |
| 3           | `==` `!=`             | igualdade              | à esquerda      |
| 4           | `<` `<=` `>` `>=`     | comparação             | à esquerda      |
| 5           | `+` `-`               | soma e subtração       | à esquerda      |
| 6           | `*` `/` `%`           | produto, divisão, resto| à esquerda      |
| 7 (maior)   | `-` `!` (unários)     | negação                | à direita       |

### Regras léxicas

| Token        | Definição (expressão regular)       | Exemplos                    |
|--------------|-------------------------------------|-----------------------------|
| `IDENT`      | `[a-zA-Z_][a-zA-Z0-9_]*`            | `x`, `tam`, `new_turtle`    |
| `INT_LIT`    | `[0-9]+`                            | `0`, `42`                   |
| `FLOAT_LIT`  | `[0-9]+ "." [0-9]+`                 | `0.7`, `100.0`              |
| `STRING_LIT` | `"\"" ( [^"\\\r\n] \| "\\" ["\\nt] )* "\""` | `"red"`, `"#FF8800"` |
| comentário   | `"//" [^\r\n]*` (descartado)        | `// desenha a base`         |
| espaço       | `[ \t\r\n]+` (descartado)           |                             |

- Identificadores diferenciam maiúsculas de minúsculas e aceitam apenas letras sem acento.
- Literais numéricos não têm sinal. Em `-30`, o `-` é o operador unário.
- O tipo `int` tem 32 bits, e o maior literal aceito é `2147483647`.
- Um literal `float` aceita no máximo 5 casas decimais, contando zeros à direita. Assim, `3.14159` é válido e `3.141592` não. Um valor grande demais para ser representado também é erro léxico.
- Um `float` exige dígitos dos dois lados do ponto, portanto `.5` e `5.` são inválidos. Essa regra também permite ler `1..10` como `1`, `..` e `10`.
- Strings ocupam uma única linha e aceitam os escapes `\"`, `\\`, `\n` e `\t`.
- Não há comentário de bloco.

**Palavras reservadas:**

```
int  float  string  bool  color  turtle  true  false
def  return  if  else  while  repeat  for  in
forward  back  turn  pen  up  down  width  goto  fill
```

## 5. Sistema de tipos e regras semânticas

A TurtleDSL tem tipagem estática, ou seja, o tipo de cada variável, parâmetro e expressão é conhecido antes da execução.

### Compatibilidade de operações

| Operação              | Operandos                                   | Resultado |
|-----------------------|---------------------------------------------|-----------|
| `+` `-` `*` `/` `%`   | `int` e `int`                               | `int`     |
| `+` `-` `*` `/` `%`   | `float` com `int` ou `float`                | `float`   |
| `+`                   | `string` e `string`                         | `string`  |
| `<` `<=` `>` `>=`     | numéricos (`int`, `float`)                  | `bool`    |
| `==` `!=`             | numéricos entre si                          | `bool`    |
| `==` `!=`             | `string`, `bool` ou `color`, ambos iguais   | `bool`    |
| `&&` `\|\|`           | `bool` e `bool`                             | `bool`    |
| `!`                   | `bool`                                      | `bool`    |
| `-` (unário)          | `int` ou `float`                            | o mesmo   |

Qualquer combinação fora da tabela é erro semântico, incluindo `string + int`, `string + float` e operações sobre `turtle`. A divisão entre dois `int` é inteira, de modo que `7 / 2` resulta em `3`. Os operadores `&&` e `||` usam curto-circuito: o operando direito só é avaliado quando necessário.

### Arredondamento

Durante a execução, o resultado `float` de `*`, `/`, `%`, `sin`, `cos` e `sqrt` é arredondado para 5 casas decimais, com a metade se afastando do zero. Dessa forma, `1.0 / 3` resulta em `0.33333` e `2.0 / 3` em `0.66667`. As demais operações e funções não arredondam. As coordenadas das tartarugas também são guardadas com 5 casas, para que o erro de ponto flutuante de um giro não apareça em `posx()` e `posy()`. Um cálculo cujo resultado não cabe em um `float` é erro de execução. Já as operações entre valores `int` que ultrapassam os 32 bits não geram erro, e o resultado dá a volta, como em Java. Assim, `2147483647 + 1` resulta em `-2147483648`.

### Promoção e conversão

- Um `int` é promovido para `float` em operações mistas e também quando um `float` é esperado (atribuição, argumento ou retorno).
- O caminho inverso não existe. Atribuir um `float` a um `int` é erro.
- Um **literal** de string que representa uma cor válida é aceito onde se espera `color` (declaração, atribuição, argumento, retorno e nos comandos `color` e `fill`). Uma variável do tipo `string` não é convertida para `color`.
- Não há outras conversões implícitas.

### Escopo

- Há um escopo global, e cada bloco `{ }` abre um escopo filho.
- Os parâmetros e o corpo de uma função compartilham o mesmo escopo. A variável de um `for` pertence ao escopo do corpo do laço.
- A busca por um nome começa no escopo atual e segue para os escopos externos.
- Um escopo interno pode declarar um nome já existente em um externo, que fica encoberto. Repetir um nome no **mesmo** escopo é erro.
- Variáveis, funções e procedimentos precisam ser declarados antes do uso. A recursão direta é permitida, pois o nome já está visível dentro do próprio corpo. A recursão mútua não é suportada.
- Uma função enxerga as variáveis globais declaradas antes dela.
- Não há sobrecarga, e os nomes das funções embutidas não podem ser redeclarados.
- Uma função com tipo de retorno precisa terminar em `return` em todos os caminhos. Um `if` só conta se os dois ramos retornam, e os laços (`while`, `repeat`, `for`) nunca contam, mesmo que o `return` esteja dentro deles.

### Erros semânticos detectados

| Erro                                          | Exemplo                                  |
|-----------------------------------------------|------------------------------------------|
| Variável não declarada                        | `forward lado;` sem declarar `lado`      |
| Redeclaração no mesmo escopo                  | `int x = 1; int x = 2;`                  |
| Redeclaração de função embutida               | `int sin = 1;`                           |
| Tipo incompatível em declaração ou atribuição | `int n = 2.5;`                           |
| Tipo incompatível em operação                 | `string s = "a" + 1;`                    |
| Tipo incompatível em comando do domínio       | `forward "dez";`                         |
| Cor inválida                                  | `color c = "banana";`                    |
| Condição que não é `bool`                     | `if (1) { }`                             |
| Quantidade ou limite que não é `int`          | `repeat 2.5 { }` ou `for i in 0..1.5 { }`|
| Função ou procedimento não declarado          | `quadrado(10);` sem definição            |
| Número errado de argumentos                   | `sqrt(1, 2);`                            |
| Tipo errado de argumento                      | `sqrt("nove");`                          |
| Procedimento usado como valor                 | `int v = arvore(10, 2);`                 |
| `return` com tipo errado                      | `def int f() { return "a"; }`            |
| `return` sem valor em função                  | `def int f() { return; }`                |
| `return` com valor em procedimento            | `def p() { return 1; }`                  |
| `return` fora de função ou procedimento       | `return;` no nível global                |
| Função com caminho sem `return`               | `def int f(int a) { if (a > 0) { return a; } }` |
| Prefixo de comando que não é `turtle`         | `int a = 1; a.forward 10;`               |

## 6. Mensagens de erro

Toda mensagem informa a fase, a linha e a coluna (ambas contadas a partir de 1), no formato abaixo.

```
Erro <fase> [linha L, coluna C]: <descrição>
```

Os exemplos a seguir mostram um erro de cada fase.

**Léxico**

```
int x = 10 @ 2;
```

```
Erro léxico [linha 1, coluna 12]: caractere inválido '@'
```

**Sintático**

```
forward 100
turn 90;
```

```
Erro sintático [linha 2, coluna 1]: esperado ';' antes de 'turn'
```

**Semântico**

```
int passos = 4;
forward distancia;
```

```
Erro semântico [linha 2, coluna 9]: variável 'distancia' não declarada
```

**Execução**

```
int zero = 0;
forward 10 / zero;
```

```
Erro de execução [linha 2, coluna 12]: divisão por zero
```

## 7. Estrutura do projeto

```
.
├── pom.xml                         build Maven (ANTLR, JUnit 5, jar executável)
├── README.md
├── examples/
│   ├── validos/                    programas que devem executar
│   └── invalidos/
│       ├── lexicos/                programas com erro léxico
│       ├── sintaticos/             programas com erro sintático
│       ├── semanticos/             programas com erro semântico
│       └── execucao/               programas com erro de execução
└── src/
    ├── main/
    │   ├── antlr4/br/turtledsl/parser/
    │   │   └── TurtleDSL.g4        gramática ANTLR
    │   └── java/br/turtledsl/
    │       ├── Main.java           ponto de entrada
    │       ├── ast/                nós da árvore sintática abstrata
    │       ├── lang/               tipos, cores e funções embutidas
    │       ├── parser/             léxico, sintático e construção da AST
    │       ├── semantic/           tabela de símbolos, escopos e tipos
    │       ├── backend/            interpretador e saída gráfica
    │       └── errors/             representação e relato de erros
    └── test/java/br/turtledsl/     testes JUnit 5
```

O lexer, o parser e o *visitor* são gerados pelo ANTLR a cada build em `target/generated-sources/antlr4`, no pacote `br.turtledsl.parser`. Por isso, não são editados à mão nem versionados.

## 8. Pré-requisitos e como rodar

### Pré-requisitos

- **JDK 21** ou superior
- **Maven 3.9** ou superior
- Acesso à internet no primeiro build, para baixar as dependências

Confira as versões em uso.

```bash
java -version
mvn -version
```

Os dois comandos precisam apontar para o Java 21 ou superior. Se o jar falhar com `UnsupportedClassVersionError`, o `java` encontrado no `PATH` é de uma versão antiga. No Windows (PowerShell), é possível chamar diretamente o Java indicado por `JAVA_HOME`.

```powershell
& "$env:JAVA_HOME\bin\java.exe" -jar target\turtledsl.jar programa.tdl
```

### Compilar

```bash
mvn clean package
```

O comando gera o parser, compila o código, executa os testes e produz `target/turtledsl.jar`.

### Executar

```bash
java -jar target/turtledsl.jar programa.tdl [--ast] [--svg saida.svg]
```

| Opção               | Efeito                                                              |
|---------------------|---------------------------------------------------------------------|
| `--ast`             | imprime a árvore sintática abstrata e prossegue com a execução      |
| `--svg saida.svg`   | exporta o desenho para um arquivo SVG em UTF-8, sem abrir a janela  |

As opções podem aparecer em qualquer ordem. O destino do `--svg` é substituído se já existir, mas não pode ser o próprio programa. Sem `--svg`, o desenho é exibido em uma janela Swing (exceto em ambientes sem interface gráfica, nos quais nenhuma janela é aberta). O código de saída do processo indica o resultado.

| Código | Significado                                                                                  |
|--------|----------------------------------------------------------------------------------------------|
| `0`    | sucesso                                                                                      |
| `1`    | erro no programa                                                                             |
| `2`    | uso incorreto (argumentos inválidos, arquivo ilegível em UTF-8 ou erro ao gravar o SVG)      |

Os erros são escritos na saída de erro. Quando a saída é redirecionada, o interpretador grava o texto em UTF-8. O Windows PowerShell 5.1 reinterpreta essa saída com a página de código do console, e por isso os acentos podem aparecer trocados em arquivos e pipes criados por ele.

**O que funciona hoje.** Todas as fases estão integradas na linha de comando: programas com erro léxico, sintático, semântico ou de execução são rejeitados com as mensagens da [seção 6](#6-mensagens-de-erro), e programas válidos exibem o desenho na janela Swing ou o exportam para SVG com `--svg`.

## 9. Casos de teste

Os programas de exemplo ficam separados pelo resultado esperado. Os de `examples/validos` devem passar por todas as fases e produzir um desenho. Já os de `examples/invalidos` são divididos nas pastas `lexicos`, `sintaticos`, `semanticos` e `execucao`, de acordo com a fase que deve rejeitá-los.

Já existem programas válidos e programas com erros léxicos, sintáticos, semânticos e de execução. Há um arquivo em `semanticos` para cada linha da tabela de erros da [seção 5](#erros-semânticos-detectados), além de casos de execução para divisão por zero, raiz negativa, RGB fora da faixa, largura zero e recursão sem fim.

Os testes automatizados usam JUnit 5.

```bash
mvn test
```

Os testes cobrem a configuração do build, as definições compartilhadas entre as fases, as análises léxica, sintática e semântica, a construção e impressão da AST, a linha de comando, a geometria, a interpretação, a exportação SVG, a conversão de coordenadas e a pintura em imagem (sem abrir janela, em modo *headless*). Os programas de `examples` também são conferidos pelos testes, e um arquivo `.tdl` novo nessas pastas passa a ser verificado automaticamente.

## 10. Status do desenvolvimento

- [x] Setup do projeto (Maven, ANTLR, JUnit 5, jar executável, estrutura de pastas)
- [x] Especificação da linguagem documentada
- [x] Definições compartilhadas (AST, formato de erro, cores e funções embutidas)
- [x] Análise léxica
- [x] Análise sintática
- [x] Construção da AST
- [x] Análise semântica
- [x] Núcleo do interpretador em memória (expressões, comandos, funções, recursão e fill)
- [x] Janela Swing e integração do núcleo com a interface gráfica
- [x] Opção `--ast`
- [x] Opção `--svg`
- [x] Integração do interpretador na linha de comando
- [x] Casos de teste válidos e inválidos (léxicos, sintáticos, semânticos e de execução)
