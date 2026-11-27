/**
 * Programa de testes repetivel (sem JUnit, so Java puro).
 *
 * O MESMO arquivo e compilado duas vezes:
 *   1) junto com original/ProcessadorPedidos.java
 *   2) junto com revisado/ProcessadorPedidos.java
 *
 * O "esperado" de cada teste e o comportamento CORRETO do sistema.
 * Por isso, no codigo original alguns testes FALHAM de proposito:
 * a falha e a prova do defeito (regra 3.7 da atividade).
 *
 * Os IDs (CT01, CT02...) e os caminhos (C1..C5 e P1..P8) sao os mesmos do README.
 */
public class TestesProcessadorPedidos {


    // ==================================================================
    // CONTADORES E CONSTANTES
    // ==================================================================

    static int quantidadePassou = 0;

    static int quantidadeFalhou = 0;

    // Tolerancia para comparar numeros double.
    static final double TOLERANCIA = 0.0001;


    // ==================================================================
    // MAIN
    // ==================================================================

    public static void main(String[] args) {

        System.out.println("==============================================================");
        System.out.println(" TESTES - ProcessadorPedidos (Cenario 3)");
        System.out.println(" Data/hora: " + java.time.LocalDateTime.now().withNano(0));
        System.out.println("==============================================================");


        testesCalcularAcrescimo();

        testesProcessar();

        testesInteracaoEEstado();

        testesComDublesDeTeste();


        System.out.println("==============================================================");
        System.out.println(" RESUMO: " + quantidadePassou + " passaram, " + quantidadeFalhou + " falharam, "
                + (quantidadePassou + quantidadeFalhou) + " no total.");
        System.out.println("==============================================================");
    }


    // ==================================================================
    // METODO calcularAcrescimo - caminhos C1 a C5
    // ==================================================================

    static void testesCalcularAcrescimo() {

        System.out.println();
        System.out.println("--- calcularAcrescimo(...) ---");

        ProcessadorPedidos processador = new ProcessadorPedidos();


        // CT01 - PIX nao tem acrescimo
        double resultado = processador.calcularAcrescimo("PIX", 100, 1);

        verificarNumero("CT01", "C1", "PIX, subtotal 100, 1 parcela", 0.0, resultado);


        // CT02 - CREDITO parcelado (8%)
        resultado = processador.calcularAcrescimo("CREDITO", 100, 3);

        verificarNumero("CT02", "C2", "CREDITO, subtotal 100, 3 parcelas", 8.0, resultado);


        // CT03 - CREDITO a vista (3%)
        resultado = processador.calcularAcrescimo("CREDITO", 100, 1);

        verificarNumero("CT03", "C3", "CREDITO, subtotal 100, 1 parcela", 3.0, resultado);


        // CT04 - limite: 2 parcelas ja e parcelado
        resultado = processador.calcularAcrescimo("CREDITO", 100, 2);

        verificarNumero("CT04", "C2 (limite)", "CREDITO, subtotal 100, 2 parcelas", 8.0, resultado);


        // CT05 - forma de pagamento desconhecida
        try {
            resultado = processador.calcularAcrescimo("BOLETO", 100, 1);

            registrar("CT05", "C4", "BOLETO, subtotal 100, 1 parcela",
                    "IllegalArgumentException", "retornou " + resultado + " (sem erro)", false);

        } catch (IllegalArgumentException e) {
            registrar("CT05", "C4", "BOLETO, subtotal 100, 1 parcela",
                    "IllegalArgumentException", "IllegalArgumentException: " + e.getMessage(), true);

        } catch (RuntimeException e) {
            registrar("CT05", "C4", "BOLETO, subtotal 100, 1 parcela",
                    "IllegalArgumentException", e.getClass().getSimpleName(), false);
        }


        // CT06 - pagamento nulo
        try {
            resultado = processador.calcularAcrescimo(null, 100, 1);

            registrar("CT06", "C5", "pagamento null, subtotal 100, 1 parcela",
                    "IllegalArgumentException", "retornou " + resultado + " (sem erro)", false);

        } catch (IllegalArgumentException e) {
            registrar("CT06", "C5", "pagamento null, subtotal 100, 1 parcela",
                    "IllegalArgumentException", "IllegalArgumentException: " + e.getMessage(), true);

        } catch (RuntimeException e) {
            registrar("CT06", "C5", "pagamento null, subtotal 100, 1 parcela",
                    "IllegalArgumentException", e.getClass().getSimpleName(), false);
        }


        // CT07 - parcelas invalidas (zero)
        try {
            resultado = processador.calcularAcrescimo("CREDITO", 100, 0);

            registrar("CT07", "C3", "CREDITO, subtotal 100, 0 parcelas",
                    "IllegalArgumentException", "retornou " + resultado + " (sem erro)", false);

        } catch (IllegalArgumentException e) {
            registrar("CT07", "C3", "CREDITO, subtotal 100, 0 parcelas",
                    "IllegalArgumentException", "IllegalArgumentException: " + e.getMessage(), true);

        } catch (RuntimeException e) {
            registrar("CT07", "C3", "CREDITO, subtotal 100, 0 parcelas",
                    "IllegalArgumentException", e.getClass().getSimpleName(), false);
        }


        // CT08 - "credito" em minusculas deve ser tratado como CREDITO
        try {
            resultado = processador.calcularAcrescimo("credito", 100, 3);

            verificarNumero("CT08", "C4", "\"credito\" minusculo, subtotal 100, 3 parcelas", 8.0, resultado);

        } catch (RuntimeException e) {
            registrar("CT08", "C4", "\"credito\" minusculo, subtotal 100, 3 parcelas",
                    "8.0", e.getClass().getSimpleName(), false);
        }
    }


    // ==================================================================
    // METODO processar - caminhos P1 a P7 (P8 e inviavel, ver README)
    // Cada teste usa um objeto NOVO, para um teste nao influenciar o outro.
    // ==================================================================

    static void testesProcessar() {

        System.out.println();
        System.out.println("--- processar(...) ---");


        // CT09 - pedido vazio
        ProcessadorPedidos processador = new ProcessadorPedidos();

        boolean aprovado = processador.processar(new double[] {}, "PIX", false, 1);

        verificarBooleano("CT09", "P1", "precos {} (vazio), PIX, nao VIP", false, aprovado);


        // CT10 - pedido normal
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {50}, "PIX", false, 1);

        verificarPedido("CT10", "P2", "precos {50}, PIX, nao VIP",
                true, 50.0, aprovado, processador.getUltimoTotal());


        // CT11 - preco negativo
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {-10}, "PIX", false, 1);

        verificarPedido("CT11", "P3", "precos {-10}, PIX, nao VIP",
                false, 0.0, aprovado, processador.getUltimoTotal());


        // CT12 - VIP com subtotal abaixo de 100 (sem desconto)
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {50}, "PIX", true, 1);

        verificarPedido("CT12", "P4", "precos {50}, PIX, VIP",
                true, 50.0, aprovado, processador.getUltimoTotal());


        // CT13 - VIP com subtotal acima de 100 (10% de desconto)
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {200}, "PIX", true, 1);

        verificarPedido("CT13", "P5", "precos {200}, PIX, VIP",
                true, 180.0, aprovado, processador.getUltimoTotal());


        // CT14 - limite: exatamente 100 nao ganha desconto
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {100}, "PIX", true, 1);

        verificarPedido("CT14", "P4 (limite)", "precos {100}, PIX, VIP (sem desconto)",
                true, 100.0, aprovado, processador.getUltimoTotal());


        // CT15 - limite: 101 ja ganha desconto
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {101}, "PIX", true, 1);

        verificarPedido("CT15", "P5 (limite)", "precos {101}, PIX, VIP",
                true, 90.9, aprovado, processador.getUltimoTotal());


        // CT16 - lista de precos nula
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(null, "PIX", false, 1);

        verificarBooleano("CT16", "P6", "precos null, PIX, objeto novo", false, aprovado);


        // CT17 - forma de pagamento nula
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {50}, null, false, 1);

        verificarBooleano("CT17", "P7", "precos {50}, pagamento null, objeto novo", false, aprovado);
    }


    // ==================================================================
    // INTERACAO ENTRE OS DOIS METODOS E ESTADO DOS ATRIBUTOS
    // ==================================================================

    static void testesInteracaoEEstado() {

        System.out.println();
        System.out.println("--- interacao processar -> calcularAcrescimo e estado ---");


        // CT18 - um pedido valido e depois um pedido com precos null no MESMO objeto
        ProcessadorPedidos processador = new ProcessadorPedidos();

        processador.processar(new double[] {50}, "PIX", false, 1);

        boolean aprovado = processador.processar(null, "PIX", false, 1);

        verificarBooleano("CT18", "P2 + P6", "1o pedido {50} ok; 2o pedido precos null", false, aprovado);


        // CT19 - um pedido valido e depois um pedido com pagamento null no MESMO objeto
        processador = new ProcessadorPedidos();

        processador.processar(new double[] {50}, "PIX", false, 1);

        aprovado = processador.processar(new double[] {80}, null, false, 1);

        verificarPedido("CT19", "P2 + P7", "1o pedido {50} ok; 2o pedido {80} pagamento null",
                false, 0.0, aprovado, processador.getUltimoTotal());


        // CT20 - VIP + CREDITO parcelado (desconto e depois acrescimo)
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {200}, "CREDITO", true, 3);

        verificarPedido("CT20", "P5 + C2", "precos {200}, CREDITO, VIP, 3 parcelas",
                true, 194.4, aprovado, processador.getUltimoTotal());


        // CT21 - CREDITO com 0 parcelas pelo processar
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {100}, "CREDITO", false, 0);

        verificarPedido("CT21", "P2 + C3", "precos {100}, CREDITO, 0 parcelas",
                false, 0.0, aprovado, processador.getUltimoTotal());


        // CT22 - arredondamento: aqui a comparacao e EXATA (centavos)
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {0.1, 0.2}, "PIX", false, 1);

        double total = processador.getUltimoTotal();

        registrar("CT22", "P2", "precos {0.1, 0.2}, PIX", "aprovado=true, total=0.3 (exato)",
                "aprovado=" + aprovado + ", total=" + total, aprovado && total == 0.3);


        // CT23 - preco NaN
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {Double.NaN, 50}, "PIX", false, 1);

        verificarBooleano("CT23", "P3", "precos {NaN, 50}, PIX", false, aprovado);


        // CT24 - preco infinito
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {Double.POSITIVE_INFINITY}, "PIX", false, 1);

        verificarBooleano("CT24", "P2", "precos {Infinito}, PIX", false, aprovado);


        // CT27 - subtotal negativo passado direto para calcularAcrescimo
        try {
            double resultado = processador.calcularAcrescimo("CREDITO", -50, 3);

            registrar("CT27", "C2", "CREDITO, subtotal -50, 3 parcelas",
                    "IllegalArgumentException", "retornou " + resultado + " (sem erro)", false);

        } catch (IllegalArgumentException e) {
            registrar("CT27", "C2", "CREDITO, subtotal -50, 3 parcelas",
                    "IllegalArgumentException", "IllegalArgumentException: " + e.getMessage(), true);
        }


        // CT28 - forma de pagamento em branco (so espacos)
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {50}, "   ", false, 1);

        verificarBooleano("CT28", "P2 + C4", "precos {50}, pagamento \"   \" (em branco)", false, aprovado);


        // CT29 - soma tao grande que o total vira infinito (overflow)
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {Double.MAX_VALUE}, "CREDITO", false, 3);

        verificarBooleano("CT29", "P2 + C2", "precos {Double.MAX_VALUE}, CREDITO, 3 parcelas", false, aprovado);


        // CT30 - valor alto, mas valido: o arredondamento nao pode estragar o total
        processador = new ProcessadorPedidos();

        aprovado = processador.processar(new double[] {1e17}, "PIX", false, 1);

        total = processador.getUltimoTotal();

        registrar("CT30", "P2 + C1", "precos {1e17}, PIX", "aprovado=true, total=1.0E17 (exato)",
                "aprovado=" + aprovado + ", total=" + total, aprovado && total == 1e17);
    }


    // ==================================================================
    // DUBLES DE TESTE (test doubles): subclasses "falsas" que trocam o
    // calcularAcrescimo para forcar caminhos que entradas normais nao alcancam.
    // ==================================================================

    // Stub: devolve um acrescimo NEGATIVO para deixar o total < 0 (caminho P8).
    static class ProcessadorComAcrescimoNegativo extends ProcessadorPedidos {

        @Override
        public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
            return -1000;
        }
    }


    // Stub: simula um erro INESPERADO (ex.: falha de um servico de taxas).
    static class ProcessadorComFalhaInesperada extends ProcessadorPedidos {

        @Override
        public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
            throw new IllegalStateException("falha simulada no calculo de taxas");
        }
    }


    static void testesComDublesDeTeste() {

        System.out.println();
        System.out.println("--- dubles de teste (stubs) ---");


        // CT25 - total negativo forcado pelo stub: pedido nao pode ser aprovado
        ProcessadorPedidos processador = new ProcessadorComAcrescimoNegativo();

        boolean aprovado = processador.processar(new double[] {50}, "PIX", false, 1);

        verificarBooleano("CT25", "P8 (com stub)", "precos {50}, stub devolve acrescimo -1000", false, aprovado);


        // CT26 - erro inesperado NAO pode ser escondido (deve chegar ao chamador)
        processador = new ProcessadorComFalhaInesperada();

        try {
            aprovado = processador.processar(new double[] {50}, "PIX", false, 1);

            registrar("CT26", "P7 (com stub)", "precos {50}, stub lanca IllegalStateException",
                    "IllegalStateException chega ao chamador", "erro escondido; retornou aprovado=" + aprovado, false);

        } catch (IllegalStateException e) {
            registrar("CT26", "P7 (com stub)", "precos {50}, stub lanca IllegalStateException",
                    "IllegalStateException chega ao chamador", "IllegalStateException: " + e.getMessage(), true);
        }
    }


    // ==================================================================
    // METODOS AUXILIARES DE VERIFICACAO
    // ==================================================================

    static void verificarNumero(String id, String caminho, String entrada, double esperado, double observado) {

        boolean passou = Math.abs(esperado - observado) < TOLERANCIA;

        registrar(id, caminho, entrada, String.valueOf(esperado), String.valueOf(observado), passou);
    }


    static void verificarBooleano(String id, String caminho, String entrada, boolean esperado, boolean observado) {

        registrar(id, caminho, entrada, "aprovado=" + esperado, "aprovado=" + observado, esperado == observado);
    }


    static void verificarPedido(String id, String caminho, String entrada,
                                boolean aprovadoEsperado, double totalEsperado,
                                boolean aprovadoObservado, double totalObservado) {

        boolean passou = (aprovadoEsperado == aprovadoObservado)
                && Math.abs(totalEsperado - totalObservado) < TOLERANCIA;

        registrar(id, caminho, entrada,
                "aprovado=" + aprovadoEsperado + ", total=" + totalEsperado,
                "aprovado=" + aprovadoObservado + ", total=" + totalObservado, passou);
    }


    static void registrar(String id, String caminho, String entrada, String esperado, String observado, boolean passou) {

        String situacao;

        if (passou) {
            situacao = "PASSOU";
            quantidadePassou++;
        } else {
            situacao = "FALHOU";
            quantidadeFalhou++;
        }

        System.out.println();
        System.out.println("[" + id + "] " + situacao + " | caminho " + caminho);
        System.out.println("       entrada   : " + entrada);
        System.out.println("       esperado  : " + esperado);
        System.out.println("       observado : " + observado);
    }
}
