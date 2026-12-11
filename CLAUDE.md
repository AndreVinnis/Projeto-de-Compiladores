# Desenvolvimento

## Comandos

No Windows, configure `JAVA_HOME` para um JDK 21 antes de executar os comandos Maven:

```powershell
$env:JAVA_HOME = 'C:\caminho\para\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn test
mvn clean package
```

## Decisões além do enunciado

- `&&` e `||` usam curto-circuito; o segundo operando só é avaliado quando necessário.
- `random(a, b)` lança erro de execução na posição da chamada se `a > b`. Para argumentos inteiros, ambos os limites são inclusivos; com algum argumento real, o limite superior é exclusivo.
- `heading()` é normalizado para `[0, 360)`.
- As coordenadas das tartarugas são arredondadas a 5 casas a cada movimento, para que o erro de ponto flutuante de um giro não apareça em `posx()` e `posy()`.
- Resultado `float` fora do intervalo representável (infinito) é erro de execução.
- O caminho de `fill` contém a posição inicial e cada posição alcançada pela tartaruga padrão, inclusive com a caneta levantada e em chamadas de função. Em preenchimentos aninhados, cada caminho ativo recebe os movimentos da tartaruga padrão. A área ocupa na lista de elementos o lugar correspondente ao início do bloco, ficando atrás dos traços produzidos dentro dele.
- O retângulo envolvente inclui metade da espessura de cada segmento. Um desenho vazio tem limites `(0, 0, 0, 0)`.
- A interpretação limita a profundidade de chamadas a 2000 e executa em uma thread com pilha solicitada de 512 MiB para produzir um erro de execução antes de um estouro de pilha.

## Próximos passos

- Ligar `Interpretador.executar(...)` ao resultado em memória e à interface gráfica.
- Implementar a janela Swing e a exportação SVG, fora do núcleo entregue nesta etapa.
- Integrar a execução do desenho à linha de comando depois que a saída gráfica estiver disponível.
