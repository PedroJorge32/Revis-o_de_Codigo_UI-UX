import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Processa pedidos: soma os precos dos itens, aplica o desconto VIP
 * e o acrescimo da forma de pagamento.
 *
 * Versao REVISADA do codigo legado (o original esta em original/ProcessadorPedidos.java).
 * Cada correcao esta marcada com um comentario "CORRECAO Rx", onde Rx e o ID
 * do problema na planilha PLANO_DE_TESTE.xlsx (aba CAIXA BRANCA (ESTATICO)).
 *
 * Regras de negocio:
 * - PIX: sem acrescimo.
 * - CREDITO a vista (1 parcela): acrescimo de 3% sobre o subtotal.
 * - CREDITO parcelado (2 ou mais parcelas): acrescimo de 8% sobre o subtotal.
 * - Cliente VIP com subtotal MAIOR que R$ 100,00: desconto de 10% (aplicado antes do acrescimo).
 * - O total final e arredondado para 2 casas decimais (centavos).
 */
public class ProcessadorPedidos {


    // ==================================================================
    // CONSTANTES
    // CORRECAO R03: numeros "magicos" viraram constantes com nome.
    // ==================================================================

    private static final double TAXA_CREDITO_A_VISTA = 0.03;

    private static final double TAXA_CREDITO_PARCELADO = 0.08;

    private static final double DESCONTO_VIP = 0.10;

    private static final double VALOR_MINIMO_DESCONTO_VIP = 100.0;


    // ==================================================================
    // ATRIBUTOS (estado do ultimo pedido processado)
    // ==================================================================

    private double ultimoTotal = 0;

    private boolean aprovado = false;

    // CORRECAO R08: guarda o motivo da recusa em vez de esconder o erro.
    private String mensagemErro = "";


    // ==================================================================
    // METODO calcularAcrescimo
    // ==================================================================

    /**
     * Calcula o acrescimo cobrado pela forma de pagamento.
     *
     * @param pagamento forma de pagamento: "PIX" ou "CREDITO" (aceita minusculas e espacos nas pontas)
     * @param subtotal  valor do pedido ja com desconto (nao pode ser negativo, NaN ou infinito)
     * @param parcelas  quantidade de parcelas (minimo 1)
     * @return valor do acrescimo
     * @throws IllegalArgumentException se algum parametro for invalido
     */
    public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {

        // --- 1) Validacao da forma de pagamento ---
        // CORRECAO R05: antes, switch(null) lancava NullPointerException.
        if (pagamento == null || pagamento.trim().isEmpty()) {
            throw new IllegalArgumentException("Forma de pagamento nao informada.");
        }


        // --- 2) Validacao das parcelas ---
        // CORRECAO R15: parcelas 0 ou negativas eram aceitas como se fossem "a vista".
        if (parcelas < 1) {
            throw new IllegalArgumentException("Quantidade de parcelas deve ser 1 ou mais. Recebido: " + parcelas);
        }


        // --- 3) Validacao do subtotal ---
        // CORRECAO R11: subtotal negativo gerava acrescimo negativo (desconto indevido). Teste CT27.
        if (!valorValido(subtotal)) {
            throw new IllegalArgumentException("Subtotal invalido: " + subtotal);
        }


        // --- 4) Padroniza o texto ---
        // CORRECAO R16: "credito" (minusculo) caia no default e nao pagava acrescimo.
        String tipoPagamento = pagamento.trim().toUpperCase();


        // --- 5) Calcula o acrescimo ---
        // CORRECAO R17: removidas as atribuicoes repetidas "acrescimo = 0".
        switch (tipoPagamento) {

            case "PIX":
                return 0;

            case "CREDITO":
                if (parcelas > 1) {
                    return subtotal * TAXA_CREDITO_PARCELADO;
                } else {
                    return subtotal * TAXA_CREDITO_A_VISTA;
                }

            default:
                // CORRECAO R16: forma desconhecida agora gera erro, e nao acrescimo zero silencioso.
                throw new IllegalArgumentException("Forma de pagamento invalida: " + pagamento);
        }
    }


    // ==================================================================
    // METODO processar
    // ==================================================================

    /**
     * Processa um pedido.
     *
     * @return true se o pedido foi aprovado; false se foi recusado
     *         (o motivo fica disponivel em getMensagemErro()).
     */
    public boolean processar(double[] precos, String pagamento, boolean vip, int parcelas) {

        // --- 1) Zera o estado ---
        // CORRECAO R09 e R10: o estado e zerado a cada chamada.
        // Antes, "aprovado" ficava true para sempre depois do primeiro pedido aprovado.
        aprovado = false;
        ultimoTotal = 0;
        mensagemErro = "";


        // --- 2) Valida a lista de precos ---
        // CORRECAO R05 e R13: lista nula ou vazia e recusada
        // (antes: NPE escondida ou pedido de R$ 0,00 aprovado).
        if (precos == null || precos.length == 0) {
            mensagemErro = "Pedido sem itens.";
            return false;
        }


        // --- 3) Soma os precos ---
        double subtotal = 0;

        for (int i = 0; i < precos.length; i++) {

            // CORRECAO R11 e R12: preco negativo, NaN ou infinito recusa o pedido
            // (antes era ignorado em silencio ou aceito).
            if (!valorValido(precos[i])) {
                mensagemErro = "Preco invalido no item " + i + ": " + precos[i];
                return false;
            }

            subtotal = subtotal + precos[i];
        }


        // --- 4) Desconto VIP ---
        if (vip && subtotal > VALOR_MINIMO_DESCONTO_VIP) {
            subtotal = subtotal - (subtotal * DESCONTO_VIP);
        }


        // --- 5) Acrescimo da forma de pagamento ---
        double acrescimo;

        try {
            acrescimo = calcularAcrescimo(pagamento, subtotal, parcelas);

        } catch (IllegalArgumentException e) {
            // CORRECAO R08: a captura NAO e vazia e so pega o erro esperado (IllegalArgumentException).
            // O motivo e guardado e o pedido e recusado. Erros inesperados nao sao escondidos.
            mensagemErro = e.getMessage();
            return false;
        }


        // --- 6) Total arredondado ---
        // CORRECAO R18: arredonda para centavos (ex.: 0.1 + 0.2 vira 0.30 e nao 0.30000000000000004).
        double total = arredondar(subtotal + acrescimo);


        // --- 7) Checagem final ---
        // CORRECAO R14: o antigo "if (total >= 0)" nunca era falso.
        // Agora a checagem final pega o unico caso real: soma muito grande que vira infinito.
        if (!valorValido(total)) {
            mensagemErro = "Total do pedido invalido: " + total;
            return false;
        }


        // --- 8) Pedido aprovado ---
        ultimoTotal = total;
        aprovado = true;

        return true;
    }


    // ==================================================================
    // GETTERS
    // ==================================================================

    /** Total do ultimo pedido processado (0 se ele foi recusado). */
    public double getUltimoTotal() {
        return ultimoTotal;
    }


    /** Motivo da recusa do ultimo pedido ("" se foi aprovado). */
    public String getMensagemErro() {
        return mensagemErro;
    }


    // ==================================================================
    // METODOS AUXILIARES (privados)
    // ==================================================================

    // Um valor em dinheiro e valido quando e um numero real, finito e nao negativo.
    private boolean valorValido(double valor) {

        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            return false;
        }

        return valor >= 0;
    }


    // Arredonda para 2 casas decimais (centavos), arredondando 0,005 para cima.
    // Usa BigDecimal porque Math.round(valor * 100) erra com valores muito grandes
    // (ele "trava" no maior long: 1e17 virava 9.2e16). Teste CT30.
    private double arredondar(double valor) {

        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            return valor;
        }

        BigDecimal valorDecimal = BigDecimal.valueOf(valor);

        return valorDecimal.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
