import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Processador de pedidos refatorado. 
 * Inclui validações de entrada, precisão com BigDecimal e isolamento de estado por transação.
 */
public class ProcessadorPedidos {
    private static final BigDecimal DESCONTO_VIP = new BigDecimal("0.90");
    private static final BigDecimal LIMITE_VIP = new BigDecimal("100.00");
    private static final BigDecimal TAXA_CREDITO_AVISTA = new BigDecimal("0.03");
    private static final BigDecimal TAXA_CREDITO_PARCELADO = new BigDecimal("0.08");

    private double ultimoTotal = 0.0;
    private boolean aprovado = false;

    /**
     * Calcula o acréscimo de acordo com a forma de pagamento e as parcelas.
     */
    public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
        if (pagamento == null || pagamento.isBlank()) {
            throw new IllegalArgumentException("Forma de pagamento obrigatória.");
        }
        if (Double.isNaN(subtotal) || Double.isInfinite(subtotal) || subtotal < 0) {
            throw new IllegalArgumentException("Subtotal inválido.");
        }
        if (parcelas < 1) {
            throw new IllegalArgumentException("O número de parcelas deve ser pelo menos 1.");
        }

        String tipoPagamento = pagamento.trim().toUpperCase();
        BigDecimal sub = BigDecimal.valueOf(subtotal);
        BigDecimal acrescimo;

        switch (tipoPagamento) {
            case "PIX":
            case "DEBITO":
            case "BOLETO":
                if (parcelas > 1) {
                    throw new IllegalArgumentException("Pagamento à vista não aceita parcelamento.");
                }
                acrescimo = BigDecimal.ZERO;
                break;
            case "CREDITO":
                BigDecimal taxa = (parcelas > 1) ? TAXA_CREDITO_PARCELADO : TAXA_CREDITO_AVISTA;
                acrescimo = sub.multiply(taxa);
                break;
            default:
                throw new IllegalArgumentException("Forma de pagamento não suportada: " + pagamento);
        }

        return acrescimo.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Processa os preços dos itens, aplica regras VIP e acréscimos, atualizando o estado do pedido.
     */
    public boolean processar(double[] precos, String pagamento, boolean vip, int parcelas) {
        // Reseta o estado para evitar vazamento de dados de execuções anteriores
        this.aprovado = false;
        this.ultimoTotal = 0.0;

        if (precos == null || precos.length == 0) {
            throw new IllegalArgumentException("A lista de preços não pode ser vazia ou nula.");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (int i = 0; i < precos.length; i++) {
            double preco = precos[i];
            if (Double.isNaN(preco) || Double.isInfinite(preco) || preco < 0) {
                throw new IllegalArgumentException("Preço inválido encontrado no índice " + i + ".");
            }
            subtotal = subtotal.add(BigDecimal.valueOf(preco));
        }

        if (subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O subtotal precisa ser maior que zero.");
        }

        if (vip && subtotal.compareTo(LIMITE_VIP) > 0) {
            subtotal = subtotal.multiply(DESCONTO_VIP).setScale(2, RoundingMode.HALF_UP);
        }

        double subtotalDouble = subtotal.doubleValue();
        double acrescimo = calcularAcrescimo(pagamento, subtotalDouble, parcelas);
        BigDecimal total = subtotal.add(BigDecimal.valueOf(acrescimo)).setScale(2, RoundingMode.HALF_UP);

        this.ultimoTotal = total.doubleValue();
        this.aprovado = true;
        return this.aprovado;
    }

    public double getUltimoTotal() {
        return ultimoTotal;
    }

    public boolean isAprovado() {
        return aprovado;
    }
}