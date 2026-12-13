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
- Áreas de `fill` com menos de 3 vértices são ignoradas na saída gráfica (SVG e Swing).
- Na exportação SVG, o `viewBox` usa margem de 10 unidades em cada lado dos limites do desenho; desenhos sem elementos visíveis usam um quadrado padrão de 400×400 centrado na origem. Números são formatados com até 5 casas decimais, sem notação científica nem zeros à direita (`Locale.ROOT`).
- Na janela Swing (tamanho inicial 800×600, `DISPOSE_ON_CLOSE`), a origem do programa fica sempre no centro com margem de 10 px; a escala só diminui quando o desenho não cabe (pela maior distância dos limites até a origem), nunca amplia, e a espessura acompanha a escala.
- `--svg` grava o arquivo em UTF-8 e não abre a janela. Sem `--svg`, a janela só abre quando `GraphicsEnvironment.isHeadless()` é falso. Erros de E/S ao gravar o SVG saem com código 2, assim como um destino que seja o próprio programa (evita sobrescrever o fonte).
- O `maven-surefire-plugin` executa os testes com `-Djava.awt.headless=true` para impedir a abertura de janelas.

## Próximos passos

- Todas as etapas previstas na especificação foram concluídas.
