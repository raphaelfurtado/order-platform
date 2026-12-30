# Negócio

## Objetivo

O sistema recebe pedidos de uma loja virtual e garante que cada um termine **confirmado** ou **cancelado**, sem vender produto que não existe e sem deixar estoque preso.

Como portfólio, o projeto comprova microsserviços, mensageria, Docker, observabilidade e infraestrutura como código.

## Quem participa

| Participante | O que espera |
| --- | --- |
| Cliente da loja | Fazer um pedido e saber como ele terminou |
| Operação da loja | Estoque correto e pedidos sem travar |
| Suporte técnico | Descobrir rapidamente onde um pedido parou |
| Recrutador ou entrevistador | Entender o projeto e as decisões em poucos minutos |

## Fluxo do pedido

1. O cliente cria o pedido.
2. O estoque dos itens é reservado.
3. O pagamento é cobrado (simulado).
4. O pedido é confirmado e o cliente é notificado.

Quando algo falha:

- **Sem estoque:** o pedido é cancelado e nada é cobrado.
- **Pagamento recusado:** o estoque é liberado e o pedido é cancelado.
- **Pagamento sem resposta:** após um tempo limite, o pedido é cancelado e o estoque é liberado.

O cliente é notificado também quando o pedido é cancelado.

## Regras de negócio

| ID | Regra |
| --- | --- |
| RN-01 | Um pedido tem um cliente e ao menos um item |
| RN-02 | A quantidade de cada item é maior que zero |
| RN-03 | O estoque disponível nunca fica negativo |
| RN-04 | O pagamento só é cobrado depois da reserva do estoque |
| RN-05 | Todo pedido cancelado libera o estoque que havia reservado, uma única vez |
| RN-06 | Um pedido confirmado ou cancelado pelo fluxo não volta a um status anterior |
| RN-07 | A mesma solicitação enviada duas vezes com a mesma chave (`Idempotency-Key`) gera um único pedido |
| RN-08 | O preço do item é definido pela loja, na tabela de produtos, e não muda depois que o pedido é criado |

## Glossário

| Termo | No código | Significado |
| --- | --- | --- |
| Pedido | `Order` | Intenção de compra de um cliente |
| Item | `OrderItem` | Produto, quantidade e preço dentro do pedido |
| Reserva | `StockReservation` | Quantidade separada para um pedido, ainda não vendida |
| Compensação | — | Ação que desfaz um passo anterior quando outro falha |
| Saga | — | Sequência de passos entre serviços que conclui ou desfaz o pedido |

## Fora do produto

Catálogo e busca de produtos, carrinho, frete, cobrança real, cadastro de clientes e interface web.

## Decisões de negócio em aberto

- [ ] O cliente pode cancelar um pedido? Até qual status? Fora da etapa 1; decidir na etapa 3.
- [ ] Pedido com estoque parcial é cancelado por inteiro?
- [ ] Qual é o tempo limite do pagamento?
- [ ] Qual regra simula a recusa do pagamento?
- [ ] Como o cliente é notificado: apenas log ou e-mail simulado?
