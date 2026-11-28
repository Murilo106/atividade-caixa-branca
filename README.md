Markdown
# Relatório Técnico — Teste de Caixa Branca (Cenário 3: Processamento de Pedidos)

## 1. Introdução e Identificação do Cenário
* **Aluno / Autor:** [Seu Nome Completo]
* **Disciplina / Turma:** [Nome da Disciplina]
* **Cenário Atribuído:** Cenário 3 — Processamento de Pedidos (`ProcessadorPedidos.java`).
* **Objetivo:** Inspecionar o código legado, modelar o fluxo de controle, calcular a complexidade ciclomática $V(G)$, planejar caminhos independentes, executar testes estruturais e apresentar uma versão refatorada mais segura, precisa e robusta.

---

## 2. Instruções de Execução
Para compilar e executar a suíte de testes automatizados (`testes/TesteProcessadorPedidos.java`), utilize os seguintes comandos no terminal:

### Testar contra o código original (legado):
```bash
mkdir -p out_orig
javac original/ProcessadorPedidos.java testes/TesteProcessadorPedidos.java -d out_orig
java -cp out_orig TesteProcessadorPedidos LEGADO
Testar contra o código revisado:
Bash
mkdir -p out_rev
javac revisado/ProcessadorPedidos.java testes/TesteProcessadorPedidos.java -d out_rev
java -cp out_rev TesteProcessadorPedidos REVISADO
3. Análise Estática (Etapa 1)
A inspeção detalhada foi registrada na aba CAIXA BRANCO (ESTÁTICO) da planilha PLANO_DE_TESTE.xlsx. Os principais pontos discutidos incluem:

Documentação e Organização: Ausência completa de JavaDoc nos métodos públicos e uso de literais mágicos dispersos (0.08, 0.03, 100, 0.90).

Validação de Entrada e Estado: Falha crítica onde o bloco catch (RuntimeException e) vazio engole NullPointerException e preserva o estado anterior de aprovado = true e ultimoTotal em execuções subsequentes com falha. Preços negativos e parcelas inválidas eram aceitos ou ignorados incorretamente.

Tratamento de Erros e Boas Práticas: Uso de aritmética de ponto flutuante (double) em valores monetários, corrigido na versão revisada por meio de BigDecimal com arredondamento seguro.

4. Grafos de Fluxo de Controle e Convenções (Etapa 2)
Os grafos foram modelados considerando nós sequenciais, decisões explícitas (if, for, switch), ramificações de case/default e desvios excepcionais para o bloco catch.

Grafo 1 (calcularAcrescimo): Disponível em diagramas/Grafo de fluxo de controle --- CalcularAcrecimo (pagamento, subtotal, parcelas).png.

Grafo 2 (processar): Disponível em diagramas/Grafo de fluxo de controle --- processar ( precos, pagamentos, vip, parcelas).png.

5. Cálculo da Complexidade Ciclomática 𝑉(𝐺)V(G)
Utilizando a fórmula 
𝑉(𝐺)=𝐸−𝑁+2𝑃 V(G)=E−N+2P (com 𝑃= 1 P=1):

calcularAcrescimo: 𝑁=9 N=9, 𝐸=11→𝑉(𝐺)=11−9+2(1)=4E=11 → V(G)=11−9+2(1)=4 regiões.

processar:𝑁=12N=12, 𝐸=17→𝑉(𝐺)=17−12+2(1)=7E=17 → V(G)=17−12+2(1)=7 regiões.

6. Caminhos Básicos Independentes

calcularAcrescimo (𝑉(𝐺)=4V(G)4): Cobertura das ramificações de PIX, Crédito parcelado, Crédito à vista e o fluxo default para pagamentos desconhecidos.

processar (𝑉(𝐺)=7V(G)=7): Cobertura do laço de preços válidos, filtragem de preços negativos, desconto VIP, fluxo normal de aprovação e desvios excepcionais mapeados para validações e exceções.

7. Matriz de Casos de Teste e Resultados
A suíte de testes cobriu 10 cenários (CT-01 a CT-10), englobando caminhos normais, valores limites e entradas inválidas.

O código legado falhou em 6 dos 10 testes (demonstrando os defeitos de mascaramento de exceção, poluição de estado e aceitação de dados inválidos).

O código revisado obteve 100% de aprovação (10/10 testes passaram com sucesso, conforme evidenciado em evidencias/execucao_testes.log).

8. Correções Implementadas e Comparação Antes/Depois
Estado Isolado: O código revisado reinicia aprovado = false e ultimoTotal = 0.0 no início de cada execução para evitar vazamentos de dados entre transações.

Validação Defensiva (Fail-Fast): Substituição do catch vazio por validações explícitas de nulos e valores negativos com lançamento imediato de IllegalArgumentException.

Precisão Financeira: Adoção rigorosa de BigDecimal com arredondamento RoundingMode.HALF_UP.

9. Limitações
A classe mantém atributos mutáveis de instância para preservar total compatibilidade com os métodos getters originais exigidos pelo escopo da atividade.

10. Conclusão
A análise de caixa branca e a refatoração permitiram eliminar falhas ocultas de robustez e segurança no código legado, garantindo confiabilidade operacional, rastreabilidade e precisão matemática ao sistema de processamento de pedidos.