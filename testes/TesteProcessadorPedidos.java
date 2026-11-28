import java.lang.reflect.Method;

public class TesteProcessadorPedidos {
    private static int totalTestes = 0;
    private static int passou = 0;
    private static int falhou = 0;

    public static void main(String[] args) {
        String modo = (args.length > 0) ? args[0].toUpperCase() : "REVISADO";
        System.out.println("=== EXECUTANDO TESTES CAIXA BRANCA - MODO: " + modo + " ===");

        executarCaso("CT-01: PIX sem desconto VIP", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            boolean ok = p.processar(new double[]{50.0, 30.0}, "PIX", false, 1);
            assertTrue(ok, "Deveria aprovar pedido PIX");
            assertEquals(80.0, p.getUltimoTotal(), 0.001, "Total PIX esperado = 80.0");
        });

        executarCaso("CT-02: CREDITO à vista (1 parcela = 3%)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            boolean ok = p.processar(new double[]{100.0}, "CREDITO", false, 1);
            assertTrue(ok, "Deveria aprovar pedido CREDITO 1x");
            assertEquals(103.0, p.getUltimoTotal(), 0.001, "Total CREDITO 1x esperado = 103.0");
        });

        executarCaso("CT-03: CREDITO parcelado (3 parcelas = 8%) + VIP (> 100)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            boolean ok = p.processar(new double[]{120.0, 80.0}, "CREDITO", true, 3);
            assertTrue(ok, "Deveria aprovar pedido VIP parcelado");
            assertEquals(194.40, p.getUltimoTotal(), 0.001, "Total esperado = 194.40");
        });

        executarCaso("CT-04: Limite VIP exato (subtotal == 100.0 não ganha desconto)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            boolean ok = p.processar(new double[]{100.0}, "PIX", true, 1);
            assertTrue(ok, "Deveria aprovar");
            assertEquals(100.0, p.getUltimoTotal(), 0.001, "Subtotal exato 100 não aplica desconto VIP");
        });

        executarCaso("CT-05: Forma de pagamento desconhecida", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            if ("LEGADO".equals(modo)) {
                boolean ok = p.processar(new double[]{50.0}, "DINHEIRO_INVALIDO", false, 1);
                System.out.println("   [OBSERVADO LEGADO] Aprovou pagamento inválido? " + ok + " | Total: " + p.getUltimoTotal());
                assertFalse(ok, "FALHA DO LEGADO: aceitou pagamento desconhecido no default");
            } else {
                assertThrows(IllegalArgumentException.class, () ->
                    p.processar(new double[]{50.0}, "DINHEIRO_INVALIDO", false, 1),
                    "Revisado deve rejeitar pagamento inválido"
                );
            }
        });

        executarCaso("CT-06: Pagamento nulo", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            if ("LEGADO".equals(modo)) {
                boolean ok = p.processar(new double[]{50.0}, null, false, 1);
                System.out.println("   [OBSERVADO LEGADO] Retorno com pagamento null: " + ok);
                assertTrue(ok, "FALHA DO LEGADO: engoliu NullPointerException no catch vazio");
            } else {
                assertThrows(IllegalArgumentException.class, () ->
                    p.processar(new double[]{50.0}, null, false, 1),
                    "Revisado deve validar pagamento nulo"
                );
            }
        });

        executarCaso("CT-07: Array nulo e vazamento de estado entre chamadas", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(new double[]{150.0}, "PIX", false, 1);
            if ("LEGADO".equals(modo)) {
                boolean segundoResultado = p.processar(null, "PIX", false, 1);
                System.out.println("   [OBSERVADO LEGADO] 2ª chamada com null retornou aprovado=" + segundoResultado + ", ultimoTotal=" + p.getUltimoTotal());
                assertFalse(segundoResultado, "FALHA DO LEGADO: preservou aprovado=true da chamada anterior!");
            } else {
                assertThrows(IllegalArgumentException.class, () ->
                    p.processar(null, "PIX", false, 1),
                    "Revisado deve rejeitar array nulo"
                );
                assertFalse(verificarAprovado(p), "Estado aprovado deve ser resetado para false");
                assertEquals(0.0, p.getUltimoTotal(), 0.001, "ultimoTotal deve ser resetado para 0.0");
            }
        });

        executarCaso("CT-08: Preço negativo na lista", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            if ("LEGADO".equals(modo)) {
                boolean ok = p.processar(new double[]{-50.0, 40.0}, "PIX", false, 1);
                System.out.println("   [OBSERVADO LEGADO] Total com item -50.0: " + p.getUltimoTotal());
                assertEquals(-10.0, p.getUltimoTotal(), 0.001, "FALHA DO LEGADO: ignorou item negativo e cobrou 40.0");
            } else {
                assertThrows(IllegalArgumentException.class, () ->
                    p.processar(new double[]{-50.0, 40.0}, "PIX", false, 1),
                    "Revisado deve rejeitar preço negativo"
                );
            }
        });

        executarCaso("CT-09: Parcelas negativas ou zero", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            if ("LEGADO".equals(modo)) {
                double acr = p.calcularAcrescimo("CREDITO", 100.0, -2);
                System.out.println("   [OBSERVADO LEGADO] Acréscimo com parcelas=-2: " + acr);
                assertEquals(-1.0, acr, 0.001, "FALHA DO LEGADO: aceitou parcelas=-2 e cobrou 3%");
            } else {
                assertThrows(IllegalArgumentException.class, () ->
                    p.calcularAcrescimo("CREDITO", 100.0, -2),
                    "Revisado deve rejeitar parcelas < 1"
                );
            }
        });

        executarCaso("CT-10: Pedido vazio (total zero)", () -> {
            ProcessadorPedidos p = new ProcessadorPedidos();
            if ("LEGADO".equals(modo)) {
                boolean ok = p.processar(new double[]{}, "PIX", false, 1);
                System.out.println("   [OBSERVADO LEGADO] Pedido vazio aprovado=" + ok + ", total=" + p.getUltimoTotal());
                assertFalse(ok, "FALHA DO LEGADO: aprovou pedido vazio com total 0.0");
            } else {
                assertThrows(IllegalArgumentException.class, () ->
                    p.processar(new double[]{}, "PIX", false, 1),
                    "Revisado deve rejeitar pedido vazio"
                );
            }
        });

        System.out.println("\n=== RESUMO (" + modo + "): Total=" + totalTestes + " | Passou=" + passou + " | Falhou=" + falhou + " ===");
    }

    private static boolean verificarAprovado(ProcessadorPedidos p) {
        try {
            Method m = p.getClass().getMethod("isAprovado");
            return (boolean) m.invoke(p);
        } catch (Exception e) {
            return false;
        }
    }

    private static void executarCaso(String nome, Runnable teste) {
        totalTestes++;
        try {
            teste.run();
            passou++;
            System.out.println("[PASSOU] " + nome);
        } catch (AssertionError | Exception e) {
            falhou++;
            System.out.println("[FALHOU] " + nome + " -> " + e.getMessage());
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void assertFalse(boolean cond, String msg) {
        if (cond) throw new AssertionError(msg);
    }

    private static void assertEquals(double esperado, double atual, double delta, String msg) {
        if (Math.abs(esperado - atual) > delta) {
            throw new AssertionError(msg + " (esperado=" + esperado + ", atual=" + atual + ")");
        }
    }

    private static void assertThrows(Class<? extends Throwable> tipo, Runnable acao, String msg) {
        try {
            acao.run();
        } catch (Throwable t) {
            if (tipo.isInstance(t)) return;
            throw new AssertionError(msg + " (lançou " + t.getClass().getSimpleName() + ")");
        }
        throw new AssertionError(msg + " (nenhuma exceção foi lançada)");
    }
}