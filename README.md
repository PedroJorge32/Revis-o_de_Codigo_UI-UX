# Atividade Caixa-Branca — Cenário 3: Processamento de Pedidos

Relatório técnico da análise estática, modelagem de fluxo, complexidade ciclomática, caminhos básicos, testes e refatoração da classe `ProcessadorPedidos`.

---

## 1. Introdução e identificação do cenário

- **Cenário atribuído:** 3 — Processamento de pedidos.
- **Classe analisada:** `ProcessadorPedidos` (Java).
- **Métodos com grafo:** `calcularAcrescimo(String pagamento, double subtotal, int parcelas)` e `processar(double[] precos, String pagamento, boolean vip, int parcelas)`. O `getUltimoTotal()` não tem grafo (regra 3.2).
- **O que a classe faz:** soma os preços de um pedido, dá 10% de desconto a cliente VIP quando o subtotal passa de R$ 100,00 e soma um acréscimo conforme a forma de pagamento (PIX = 0%, crédito à vista = 3%, crédito parcelado = 8%). Guarda o resultado nos atributos `ultimoTotal` e `aprovado`.
- **Interação entre os métodos:** `processar` chama `calcularAcrescimo` na linha 36, passando o subtotal **já com desconto VIP**. Uma exceção lançada dentro de `calcularAcrescimo` (ex.: `pagamento == null`) sobe para `processar` e é engolida pelo `catch` vazio das linhas 41-43.

### Estrutura do repositório

```
atividade-caixa-branca/
├── original/ProcessadorPedidos.java    # código-base SEM alterações (versão de referência)
├── revisado/ProcessadorPedidos.java    # código corrigido e comentado
├── testes/
│   ├── TestesProcessadorPedidos.java   # programa de testes repetível (Java puro, sem JUnit)
│   └── executar-testes.bat             # compila e roda os testes nas duas versões
├── diagramas/
│   ├── grafo_calcularAcrescimo.png / .dot   # imagem + arquivo-fonte (Graphviz)
│   └── grafo_processar.png / .dot           # imagem + arquivo-fonte (Graphviz)
├── evidencias/                         # saídas dos testes e índice das capturas
├── PLANO_DE_TESTE.xlsx                 # somente a aba CAIXA BRANCA (ESTÁTICO) preenchida
├── .vscode/settings.json               # configuração do VS Code (seção 2, opção C)
└── README.md                           # este relatório
```

> **Numeração de linhas:** segue exatamente a imagem do código-base fornecida (a linha 1 não aparece na imagem e foi mantida em branco), para que as referências "l.X" da planilha e deste relatório batam com o original.

---

## 2. Instruções de execução

**Requisito:** JDK 17 ou superior (`javac -version`). Executado com JDK 26.0.1 no Windows 11 (ver `evidencias/versao-java.txt`).

### Opção A — script (Windows)

Na pasta `atividade-caixa-branca`:

```bat
testes\executar-testes.bat
```

O script compila o mesmo arquivo de testes duas vezes (uma com o **original**, outra com o **revisado**), executa e salva as saídas em `evidencias/saida-testes-original.txt` e `evidencias/saida-testes-revisado.txt`.

### Opção B — comandos manuais (qualquer sistema)

```bash
# Original
javac -encoding UTF-8 -d build/original original/ProcessadorPedidos.java testes/TestesProcessadorPedidos.java
java -cp build/original TestesProcessadorPedidos

# Revisado
javac -encoding UTF-8 -d build/revisado revisado/ProcessadorPedidos.java testes/TestesProcessadorPedidos.java
java -cp build/revisado TestesProcessadorPedidos
```

### Opção C — VS Code

Abra a pasta `atividade-caixa-branca` (não a pasta acima dela). O arquivo `.vscode/settings.json` informa à extensão Java da Red Hat que os testes usam a classe de `revisado/`. Se a extensão *Language Support for Java by Oracle* também estiver instalada, desative-a neste workspace (Extensões → Disable (Workspace)): ela ignora esse arquivo e mostra um falso `cannot find symbol ProcessadorPedidos`. Para rodar no **original**, use a opção A ou B.

### Como ler o resultado

O "esperado" de cada teste é o **comportamento correto**. Assim, no original, os testes que revelam defeitos **falham de propósito** (regra 3.7) e no revisado todos passam.

| Versão | Passaram | Falharam | Total |
|---|---|---|---|
| Original | 14 | 16 | 30 |
| Revisado | 30 | 0 | 30 |

---

## 3. Análise estática (Etapa 1)

O registro completo está na planilha **`PLANO_DE_TESTE.xlsx`, aba `CAIXA BRANCA (ESTÁTICO)`** (21 itens). As colunas do modelo (ID, ITEM, STATUS, ARTEFATO COM ERRO, CORREÇÕES) foram mantidas e, à direita, foram acrescentadas CATEGORIA, SEVERIDADE, JUSTIFICATIVA DA SEVERIDADE e RISCO/CONSEQUÊNCIA, que a atividade exige. As demais abas da planilha não foram alteradas.

Captura da aba preenchida: [`evidencias/print-05-planilha-caixa-branca.png`](evidencias/print-05-planilha-caixa-branca.png).

Resumo dos achados mais importantes:

| ID | Local | Ocorrência | Severidade |
|---|---|---|---|
| 9 | `processar`, l.4/39/44 | `aprovado` nunca volta a `false`: após 1 pedido aprovado, todo pedido seguinte com erro também retorna `true` | **Crítica** |
| 8 | `processar`, l.41-43 | `catch (RuntimeException e) {}` vazio e genérico esconde qualquer erro | Alta |
| 5 | `calcularAcrescimo` l.8; `processar` l.28 | `switch(null)` e `precos.length` com `null` geram `NullPointerException` | Alta |
| 10 | `processar` l.38; `getUltimoTotal` l.48 | `ultimoTotal` fica com o valor de um pedido anterior quando o atual falha | Alta |
| 11 | `processar`, l.29-31 | preço negativo é ignorado em silêncio e o pedido é aprovado | Alta |
| 16 | `calcularAcrescimo`, l.19-20 | `"BOLETO"` ou `"credito"` (minúsculo) caem no `default` com acréscimo 0, sem erro | Alta |
| 21 | `processar`, l.25 | entradas (preços, `vip`) aceitas sem validação — risco de manipulação | Alta |
| 12 | `processar`, l.29/37 | `NaN` é ignorado; `Infinity` é aprovado | Média |
| 13 | `processar`, l.28/37 | pedido sem itens (`{}`) é aprovado com total 0 | Média |
| 14 | `processar`, l.37 | `if (total >= 0)` é sempre verdadeiro (ramo falso inviável) | Média |
| 15 | `calcularAcrescimo`, l.13 | parcelas 0 ou negativas viram "à vista" | Média |
| 18 | l.7/26/30/34/36 | `double` para dinheiro, sem arredondamento (0.1 + 0.2 = 0.30000000000000004) | Média |
| 7 | atributos l.3-4 | classe mistura cálculo com estado mutável; não é thread-safe | Média |
| 1, 2, 3, 17, 19 | vários | falta de documentação, números mágicos, código redundante, fronteiras não documentadas | Baixa |
| 4, 6, 20 | — | sem laço infinito, sem variável não inicializada, sem recursos externos | Não se aplica |

**Recursos externos:** a classe não abre arquivos, conexões ou streams, então não há o que fechar (item 20). O risco de "recurso externo" aqui é o tratamento de exceção, que é o ponto mais fraco do código.

---

## 4. Grafos de fluxo de controle e convenções

### Convenções adotadas

1. **Nó** = um bloco de comandos sequenciais ou uma decisão. Entrada e saída do método são nós próprios.
2. **Decisões explícitas:** `if`, condição do `for` (incluindo a aresta de **término do laço**) e `switch`.
3. **Condição composta** `vip && subtotal > 100` foi separada em **dois nós de decisão** (6 e 7), porque o `&&` faz curto-circuito: se `vip` é falso, `subtotal > 100` nem é avaliado.
4. **switch:** um nó de decisão com uma aresta por `case` e uma para o `default`. Com k saídas, conta como k − 1 predicados.
5. **break e return:** o `break` é a aresta que sai do `case` e vai para o fim do `switch`; o `return` é a aresta do nó de retorno para o nó de saída.
6. **Exceções modeladas** (setas vermelhas tracejadas, **contadas** em E):
   - `calcularAcrescimo`: `switch (pagamento)` com `pagamento == null` lança `NullPointerException`. Como o método não tem `try/catch`, a aresta vai do nó 2 direto para a **saída** (a exceção sai do método). Por isso o `switch` tem 4 saídas.
   - `processar`: (a) `precos.length` com `precos == null` → NPE no nó 2 → `catch` (nó 12); (b) a chamada `calcularAcrescimo(...)` com `pagamento == null` → NPE no nó 9 → `catch` (nó 12).
7. **Exceções NÃO modeladas** (por serem impossíveis ou irrelevantes neste código): `ArrayIndexOutOfBoundsException` (o índice é sempre limitado por `precos.length`), `OutOfMemoryError`/`StackOverflowError` (erros da JVM, não são `RuntimeException`).

### 4.1 Grafo de `calcularAcrescimo(...)`

![Grafo calcularAcrescimo](diagramas/grafo_calcularAcrescimo.png)

Arquivo-fonte: [`diagramas/grafo_calcularAcrescimo.dot`](diagramas/grafo_calcularAcrescimo.dot).

| Nó | Linhas | Conteúdo |
|---|---|---|
| 1 | 6-7 | entrada; `acrescimo = 0` |
| 2 | 8 | `switch (pagamento)` — decisão |
| 3 | 9-11 | `case "PIX": acrescimo = 0; break;` |
| 4 | 12-13 | `case "CREDITO": if (parcelas > 1)` — decisão |
| 5 | 14 | `acrescimo = subtotal * 0.08` |
| 6 | 15-16 | `else: acrescimo = subtotal * 0.03` |
| 7 | 17-18 | fim do `if`; `break` |
| 8 | 19-20 | `default: acrescimo = 0` |
| 9 | 21-22 | `return acrescimo` |
| 10 | 23 | saída do método |

**Arestas (13):** 1→2, 2→3 (PIX), 2→4 (CREDITO), 2→8 (default), **2→10 (NPE)**, 4→5 (parcelas > 1), 4→6 (parcelas ≤ 1), 5→7, 6→7, 3→9 (break), 7→9 (break), 8→9, 9→10 (return).

### 4.2 Grafo de `processar(...)`

![Grafo processar](diagramas/grafo_processar.png)

Arquivo-fonte: [`diagramas/grafo_processar.dot`](diagramas/grafo_processar.dot).

| Nó | Linhas | Conteúdo |
|---|---|---|
| 1 | 25-28 | entrada; `subtotal = 0`; início do `try`; `i = 0` |
| 2 | 28 | `i < precos.length ?` — decisão (pode lançar NPE) |
| 3 | 29 | `if (precos[i] >= 0)` — decisão |
| 4 | 30 | `subtotal += precos[i]` |
| 5 | 28 | `i++` |
| 6 | 33 | `vip ?` — decisão (1ª parte do `&&`) |
| 7 | 33 | `subtotal > 100 ?` — decisão (2ª parte do `&&`) |
| 8 | 34 | `subtotal = subtotal * 0.90` |
| 9 | 36 | `total = subtotal + calcularAcrescimo(...)` — retorno normal ou NPE |
| 10 | 37 | `if (total >= 0)` — decisão |
| 11 | 38-39 | `ultimoTotal = total; aprovado = true` |
| 12 | 41-43 | `catch (RuntimeException e) { }` vazio |
| 13 | 44 | `return aprovado` |
| 14 | 45 | saída do método |

**Arestas (20):** 1→2, 2→3 (i < length), 2→6 (fim do laço), **2→12 (NPE precos)**, 3→4, 3→5, 4→5, 5→2 (volta do laço), 6→7 (vip), 6→9 (!vip), 7→8 (> 100), 7→9 (≤ 100), 8→9, 9→10 (normal), **9→12 (NPE pagamento)**, 10→11, 10→13 (total < 0), 11→13, 12→13, 13→14.

---

## 5. Cálculo de V(G) por método

Fórmula: **V(G) = E − N + 2P**, com P = 1 (cada método é um único componente conectado).

| Método | N | E | P | V(G) = E − N + 2P | Checagem por decisões | Checagem por regiões |
|---|---|---|---|---|---|---|
| `calcularAcrescimo` | 10 | 13 | 1 | 13 − 10 + 2 = **5** | switch com 4 saídas (PIX, CREDITO, default, NPE) = 3 predicados + `if (parcelas > 1)` = 1 → 4 + 1 = **5** | 4 regiões internas + 1 externa = **5** |
| `processar` | 14 | 20 | 1 | 20 − 14 + 2 = **8** | nó 2 (3 saídas: continua, termina, NPE) = 2 + nó 3 = 1 + nó 6 = 1 + nó 7 = 1 + nó 9 (normal/NPE) = 1 + nó 10 = 1 → 7 + 1 = **8** | 7 regiões internas + 1 externa = **8** |

**Observações sobre as convenções:**

- Se as arestas de exceção **não** fossem modeladas, teríamos V(G) = 4 em `calcularAcrescimo` (switch de 3 saídas + if) e V(G) = 6 em `processar`. A diferença (+1 e +2) vem exatamente das arestas vermelhas, que foram incluídas porque a regra 3.3 pede que os desvios para o `catch` sejam representados.
- Se o `&&` da linha 33 fosse contado como uma decisão só, `processar` teria V(G) = 7. A separação foi adotada porque são duas condições independentes que precisam de casos de teste próprios.
- Os desenhos são planares (nenhuma aresta cruza outra), por isso a contagem de regiões é válida.

---

## 6. Caminhos básicos independentes

Cada caminho novo acrescenta pelo menos uma aresta que nenhum caminho anterior usou (em **negrito**), o que garante a independência linear. O número de caminhos é igual a V(G). Em laços, o caminho básico usa **zero** ou **uma** volta; não se enumeram todas as repetições possíveis.

### 6.1 `calcularAcrescimo` — V(G) = 5

| Caminho | Nós percorridos | Aresta nova | Condição de execução |
|---|---|---|---|
| C1 | 1-2-3-9-10 | 2→3, 3→9 (e base 1→2, 9→10) | `pagamento = "PIX"` |
| C2 | 1-2-4-5-7-9-10 | 2→4, 4→5, 5→7, 7→9 | `pagamento = "CREDITO"` e `parcelas > 1` |
| C3 | 1-2-4-6-7-9-10 | 4→6, 6→7 | `pagamento = "CREDITO"` e `parcelas <= 1` |
| C4 | 1-2-8-9-10 | 2→8, 8→9 | `pagamento` diferente de "PIX"/"CREDITO" (ex.: "BOLETO", "credito") |
| C5 | 1-2-10 | 2→10 (exceção) | `pagamento == null` → NullPointerException |

### 6.2 `processar` — V(G) = 8

| Caminho | Nós percorridos | Aresta nova | Condição de execução |
|---|---|---|---|
| P1 | 1-2-6-9-10-11-13-14 | 1→2, 2→6, 6→9, 9→10, 10→11, 11→13, 13→14 | `precos = {}` (laço não executa), `vip = false`, pagamento válido |
| P2 | 1-2-3-4-5-2-6-9-10-11-13-14 | 2→3, 3→4, 4→5, 5→2 | 1 preço ≥ 0, `vip = false` (1 iteração do laço) |
| P3 | 1-2-3-5-2-6-9-10-11-13-14 | 3→5 | 1 preço < 0 (ou NaN), `vip = false` |
| P4 | 1-2-3-4-5-2-6-7-9-10-11-13-14 | 6→7, 7→9 | `vip = true` e `subtotal <= 100` |
| P5 | 1-2-3-4-5-2-6-7-8-9-10-11-13-14 | 7→8, 8→9 | `vip = true` e `subtotal > 100` |
| P6 | 1-2-12-13-14 | 2→12, 12→13 | `precos == null` → NPE capturada |
| P7 | 1-2-3-4-5-2-6-9-12-13-14 | 9→12 | `pagamento == null` → NPE em `calcularAcrescimo`, capturada |
| P8 | 1-2-6-9-10-13-14 | 10→13 | `total < 0` — **INVIÁVEL** com o código real (ver 6.3) |

### 6.3 Caminho inviável (P8)

O subtotal só soma preços `>= 0` (linha 29) e o acréscimo é `subtotal × 0,03` ou `× 0,08`, também não negativo. Mesmo `-0.0` passa no `>= 0`, e `Infinity` continua positivo. Portanto **não existe entrada** que faça `total < 0`: a aresta 10→13 faz parte da base, mas nunca é percorrida com o `calcularAcrescimo` real. Isso mostra que a validação `if (total >= 0)` é código morto (achado ID 14). O caminho foi exercitado com um **dublê de teste** (CT25, seção 7.3).

---

## 7. Matriz de casos de teste e resultados

Evidência: `evidencias/saida-testes-original.txt` e `evidencias/saida-testes-revisado.txt` (gerados pelo `testes\executar-testes.bat`). Pré-condição comum: **objeto `ProcessadorPedidos` novo** em cada teste, salvo quando indicado.

### 7.1 `calcularAcrescimo`

| ID | Caminho | Tipo | Entrada | Resultado esperado | Observado ORIGINAL | Situação ORIG. | Observado REVISADO | Situação REV. |
|---|---|---|---|---|---|---|---|---|
| CT01 | C1 | normal | "PIX", 100, 1 | 0.0 | 0.0 | Passou | 0.0 | Passou |
| CT02 | C2 | normal | "CREDITO", 100, 3 | 8.0 | 8.0 | Passou | 8.0 | Passou |
| CT03 | C3 | normal | "CREDITO", 100, 1 | 3.0 | 3.0 | Passou | 3.0 | Passou |
| CT04 | C2 | limite | "CREDITO", 100, 2 | 8.0 | 8.0 | Passou | 8.0 | Passou |
| CT05 | C4 | inválida | "BOLETO", 100, 1 | IllegalArgumentException | retornou 0.0 | **Falhou** | IllegalArgumentException | Passou |
| CT06 | C5 | erro | null, 100, 1 | IllegalArgumentException | NullPointerException | **Falhou** | IllegalArgumentException | Passou |
| CT07 | C3 | inválida | "CREDITO", 100, 0 | IllegalArgumentException | retornou 3.0 | **Falhou** | IllegalArgumentException | Passou |
| CT08 | C4 | inválida | "credito", 100, 3 | 8.0 | 0.0 | **Falhou** | 8.0 | Passou |

### 7.2 `processar`

| ID | Caminho | Tipo | Entrada (precos, pagamento, vip, parcelas) | Resultado esperado | Observado ORIGINAL | Situação ORIG. | Observado REVISADO | Situação REV. |
|---|---|---|---|---|---|---|---|---|
| CT09 | P1 | limite | {}, PIX, false, 1 | aprovado=false | true | **Falhou** | false | Passou |
| CT10 | P2 | normal | {50}, PIX, false, 1 | true, total 50.0 | true, 50.0 | Passou | true, 50.0 | Passou |
| CT11 | P3 | inválida | {-10}, PIX, false, 1 | false, total 0.0 | true, 0.0 | **Falhou** | false, 0.0 | Passou |
| CT12 | P4 | normal | {50}, PIX, true, 1 | true, total 50.0 | true, 50.0 | Passou | true, 50.0 | Passou |
| CT13 | P5 | normal | {200}, PIX, true, 1 | true, total 180.0 | true, 180.0 | Passou | true, 180.0 | Passou |
| CT14 | P4 | limite | {100}, PIX, true, 1 | true, total 100.0 (sem desconto) | true, 100.0 | Passou | true, 100.0 | Passou |
| CT15 | P5 | limite | {101}, PIX, true, 1 | true, total 90.9 | true, 90.9 | Passou | true, 90.9 | Passou |
| CT16 | P6 | erro | null, PIX, false, 1 | false | false | Passou | false | Passou |
| CT17 | P7 | erro | {50}, null, false, 1 | false | false | Passou | false | Passou |

### 7.3 Interação entre os métodos, estado e dublês de teste

| ID | Caminho | Tipo | Entrada / pré-condição | Resultado esperado | Observado ORIGINAL | Situação ORIG. | Observado REVISADO | Situação REV. |
|---|---|---|---|---|---|---|---|---|
| CT18 | P2 + P6 | estado | **mesmo objeto**: 1º {50} PIX ok; 2º `precos = null` | false | **true** | **Falhou** | false | Passou |
| CT19 | P2 + P7 | estado | **mesmo objeto**: 1º {50} PIX ok; 2º {80}, `pagamento = null` | false, total 0.0 | **true, 50.0** | **Falhou** | false, 0.0 | Passou |
| CT20 | P5 + C2 | interação | {200}, CREDITO, true, 3 | true, total 194.4 (180 + 8%) | true, 194.4 | Passou | true, 194.4 | Passou |
| CT21 | P2 + C3 | inválida | {100}, CREDITO, false, 0 | false, total 0.0 | true, 103.0 | **Falhou** | false, 0.0 | Passou |
| CT22 | P2 | limite | {0.1, 0.2}, PIX, false, 1 | true, total **exatamente** 0.3 | 0.30000000000000004 | **Falhou** | 0.3 | Passou |
| CT23 | P3 | inválida | {NaN, 50}, PIX, false, 1 | false | true | **Falhou** | false | Passou |
| CT24 | P2 | inválida | {Infinity}, PIX, false, 1 | false | true | **Falhou** | false | Passou |
| CT25 | P8 | dublê | stub: `calcularAcrescimo` devolve −1000; {50} | false | false | Passou | false | Passou |
| CT26 | P7 | dublê | stub: `calcularAcrescimo` lança IllegalStateException | exceção chega ao chamador | erro escondido, retornou false | **Falhou** | IllegalStateException propagada | Passou |
| CT27 | C2 | inválida | `calcularAcrescimo("CREDITO", -50, 3)` | IllegalArgumentException | retornou −4.0 | **Falhou** | IllegalArgumentException | Passou |
| CT28 | P2 + C4 | inválida | {50}, pagamento "   " (em branco), false, 1 | false | true | **Falhou** | false | Passou |
| CT29 | P2 + C2 | limite | {Double.MAX_VALUE}, CREDITO, false, 3 (total vira infinito) | false | true | **Falhou** | false | Passou |
| CT30 | P2 + C1 | limite | {1e17}, PIX, false, 1 | true, total **exatamente** 1.0E17 | true, 1.0E17 | Passou | true, 1.0E17 | Passou |

**Testes que comprovam as correções:** CT18 e CT19 (estado `aprovado`/`ultimoTotal` — ID 9 e 10), CT26 (catch vazio — ID 8), CT06 e CT16/CT17 (NPE — ID 5), CT11 e CT23/CT24 (preços inválidos — IDs 11 e 12), CT09 (pedido vazio — ID 13), CT05/CT08 (forma de pagamento — ID 16), CT07/CT21 (parcelas — ID 15), CT22 e CT30 (arredondamento — ID 18), CT27 (subtotal negativo — ID 11), CT28 (pagamento em branco — ID 16), CT29 (total que vira infinito — IDs 12 e 14).

**Capturas da execução no original** (índice completo em [`evidencias/LEIA-ME.md`](evidencias/LEIA-ME.md)):

![Compilação e CT01-CT06](evidencias/print-01-original-compilacao-CT01-CT06.png)

![CT17-CT28: defeito de estado](evidencias/print-03-original-CT17-CT28-defeito-de-estado.png)

![Dublês e resumo do original](evidencias/print-04-original-stubs-e-resumo.png)

**Cobertura:** no original, todos os 5 caminhos de `calcularAcrescimo` e os 8 caminhos de `processar` foram exercitados (P8 somente com dublê).

### 7.4 Caminhos difíceis de induzir e estratégia de simulação (2.6)

| Caminho / situação | Por que é difícil | Estratégia usada ou sugerida |
|---|---|---|
| P8 (`total < 0`) | impossível com o `calcularAcrescimo` real | **Stub** por herança (`ProcessadorComAcrescimoNegativo`) que sobrescreve `calcularAcrescimo` e devolve −1000 (CT25) |
| Erro inesperado dentro de `calcularAcrescimo` (ex.: falha de serviço de taxas no futuro) | o código atual só lança NPE | **Stub** que lança `IllegalStateException` (CT26), mostrando que o original esconde o erro |
| Soma que vira `Infinity` por overflow (valores perto de `Double.MAX_VALUE`) | exige valores absurdos | entrada direta: `Double.POSITIVE_INFINITY` (CT24) e `Double.MAX_VALUE` com crédito de 8% (CT29); em sistema real, limitar o valor máximo do item |
| Uso concorrente do mesmo objeto (duas threads em `processar`) | depende de escalonamento das threads, não é determinístico | não executado; sugestão: teste de estresse com `ExecutorService` ou, melhor, eliminar o estado compartilhado (retornar um objeto resultado) |

Os dublês ficam no próprio `TestesProcessadorPedidos.java` (classes internas), sem bibliotecas como Mockito, para manter o projeto simples.

---

## 8. Correções implementadas e comparação antes/depois

### 8.1 Correções (código em `revisado/ProcessadorPedidos.java`, marcadas com `// CORRECAO Rx`)

| ID planilha | Correção | Teste que comprova |
|---|---|---|
| 9, 10 | `aprovado = false; ultimoTotal = 0; mensagemErro = ""` no início de `processar` | CT18, CT19 |
| 8 | removido `catch (RuntimeException e) {}`; agora só captura `IllegalArgumentException`, **guarda o motivo** em `mensagemErro` e recusa o pedido; erros inesperados sobem | CT26 |
| 5 | `pagamento` nulo → `IllegalArgumentException`; `precos` nulo → pedido recusado | CT06, CT16, CT17 |
| 11, 12 | método `valorValido` recusa preço negativo, NaN ou infinito | CT11, CT23, CT24, CT27 |
| 13 | lista vazia → "Pedido sem itens." | CT09 |
| 14 | removido `if (total >= 0)` inútil; ficou só a checagem de total finito | CT25, CT29 |
| 15 | `parcelas < 1` → `IllegalArgumentException` | CT07, CT21 |
| 16 | pagamento em branco é recusado; `trim().toUpperCase()`; `default` lança `IllegalArgumentException` | CT05, CT08, CT28 |
| 18 | total arredondado para centavos com `BigDecimal.setScale(2, RoundingMode.HALF_UP)` (o `Math.round(valor * 100)` foi descartado porque erra com valores acima de ~9,2 × 10^16) | CT22, CT30 |
| 3, 17 | constantes nomeadas no lugar de números mágicos; removidas atribuições repetidas | revisão de código |
| 1 | Javadoc na classe e nos métodos | revisão de código |
| novo | `getMensagemErro()` informa o motivo da recusa | sem teste automatizado: o método não existe no original, e o mesmo programa de testes precisa compilar com as duas versões (ver Limitações) |

As regras de negócio **não mudaram**: mesmas taxas (0%, 3%, 8%), mesmo desconto VIP (10% acima de R$ 100,00, aplicado antes do acréscimo). A assinatura dos métodos públicos também é a mesma, por isso o mesmo programa de testes roda nas duas versões.

### 8.2 Comparação

| Aspecto | Original | Revisado |
|---|---|---|
| Segurança | aceita preço negativo/NaN/infinito e forma de pagamento qualquer | valida todas as entradas e recusa com motivo |
| Confiabilidade | resultado depende de chamadas anteriores (`aprovado` "grudado" em true) | cada chamada começa do zero; resultado só depende da entrada |
| Tratamento de erros | `catch` vazio e genérico engole tudo | captura só o erro esperado, registra o motivo; erro inesperado não é escondido |
| Legibilidade | números mágicos, sem documentação, código repetido | constantes nomeadas, Javadoc, comentários de cada correção |
| Precisão | 0.1 + 0.2 = 0.30000000000000004 | arredondado para centavos |

### 8.3 Mudança na complexidade ciclomática

No revisado as exceções viraram **decisões explícitas** (`if` + `throw`), então são contadas como predicados normais.

| Método | V(G) original | V(G) revisado | Contagem no revisado |
|---|---|---|---|
| `calcularAcrescimo` | 5 | **8** | `pagamento == null` (1) + `isEmpty()` (1) + `parcelas < 1` (1) + `!valorValido(subtotal)` (1) + switch de 3 saídas (2) + `parcelas > 1` (1) = 7 → 7 + 1 = 8 |
| `processar` | 8 | **9** | `precos == null` (1) + `length == 0` (1) + `for` (1) + `!valorValido(preco)` (1) + `vip` (1) + `subtotal > 100` (1) + `catch` (1) + `!valorValido(total)` (1) = 8 → 8 + 1 = 9 |
| `valorValido` (novo, privado) | — | 3 | `isNaN` (1) + `isInfinite` (1) → 3 |
| `arredondar` (novo, privado) | — | 3 | `isNaN` (1) + `isInfinite` (1) → 3 |

A complexidade **aumentou**, e isso é esperado: as novas decisões são validações que antes não existiam. O código ficou mais seguro e mais legível mesmo sem reduzir V(G) (regra 3.5 da Etapa 3). A complexidade extra também ficou isolada em métodos auxiliares pequenos (`valorValido`, `arredondar`).

---

## 9. Limitações

- O revisado continua usando `double` nos cálculos e só usa `BigDecimal` no arredondamento final. Em um sistema financeiro real, todos os cálculos deveriam ser feitos com `BigDecimal`.
- Não existe limite máximo de parcelas nem de valor por item: essas regras dependem do negócio e não foram inventadas.
- A classe revisada ainda guarda estado (`ultimoTotal`, `aprovado`, `mensagemErro`) para manter a mesma interface do original; por isso **não é segura para uso por várias threads ao mesmo tempo**. O teste de concorrência não foi executado.
- A flag `vip` continua chegando como parâmetro; a validação de que o cliente é VIP de verdade é responsabilidade de outra camada.
- Os testes são um programa Java simples (sem JUnit) para não depender de bibliotecas; o resultado é verificado pela saída do terminal.
- `getMensagemErro()` (novo no revisado) não é chamado pelos testes, porque o mesmo arquivo de testes precisa compilar também com o original. As mensagens que aparecem nos testes CT05-CT07 e CT27 vêm das exceções de `calcularAcrescimo`.
- A pasta `build/` é gerada automaticamente (pelo script e pelo VS Code) e não precisa ir para o repositório.
- As imagens `.png` foram desenhadas com posições fixas para ficarem legíveis; os arquivos `.dot` descrevem os mesmos grafos e podem ser abertos em qualquer visualizador Graphviz (ex.: GraphvizOnline). O layout automático pode ficar diferente, mas os nós e as arestas são os mesmos.

---

## 10. Conclusão e referências

A análise mostrou que o código original **funciona nos caminhos felizes** (CT01-CT04, CT10, CT12-CT15, CT20), mas falha na maioria das situações de erro, e de forma silenciosa. Os únicos erros que ele trata (CT16, CT17) só funcionam com um objeto novo: se o mesmo objeto já aprovou um pedido, esses mesmos erros passam a ser aprovados. O defeito mais grave é a combinação do atributo `aprovado` que nunca volta a `false` com o `catch` vazio: depois do primeiro pedido aprovado, **qualquer pedido com erro passa a ser aprovado** (CT18, CT19). A modelagem do grafo também revelou um caminho inviável (P8), prova de que a validação `total >= 0` não protege nada.

A versão revisada corrige o item crítico e os itens de severidade alta que estão dentro da classe, mantém as regras de negócio e a interface pública, e passa nos 30 testes. Ficaram parcialmente resolvidos, por dependerem de decisões fora da classe: a origem confiável da flag `vip` (ID 21), o estado compartilhado entre threads (ID 7) e o uso de `BigDecimal` em todos os cálculos (ID 18) — ver Limitações. A complexidade ciclomática subiu (5→8 e 8→9) por causa das validações adicionadas, o que mostra que reduzir V(G) não é o único caminho para melhorar a qualidade.

**Referências**

- McCABE, T. J. *A Complexity Measure*. IEEE Transactions on Software Engineering, SE-2(4), 1976.
- PRESSMAN, R. S.; MAXIM, B. R. *Engenharia de Software: uma abordagem profissional*. 8. ed. AMGH, 2016 — capítulo sobre teste caixa-branca e teste de caminho básico.
- Oracle. *The Java Language Specification* — seção sobre o comando `switch` (NullPointerException com seletor nulo).
