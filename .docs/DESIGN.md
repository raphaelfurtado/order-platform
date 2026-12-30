# Design técnico

Como os serviços se comportam por dentro: status, eventos, saga e padrões. A visão geral está em [ARCHITECTURE.md](ARCHITECTURE.md). Este é o desenho proposto; cada spec confirma os detalhes da sua parte.

## Status do pedido

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> RESERVED: estoque reservado
    CREATED --> CANCELLED: sem estoque ou tempo esgotado
    RESERVED --> PAID: pagamento aprovado
    RESERVED --> CANCELLED: pagamento recusado ou tempo esgotado
    PAID --> CONFIRMED: pedido concluído
    CONFIRMED --> [*]
    CANCELLED --> [*]
```

`OrderStatus` define as transições válidas e `Order` rejeita as demais.

## Eventos

| Evento | Produtor | Consumidores | Efeito |
| --- | --- | --- | --- |
| `OrderCreated` | order | inventory | Reserva o estoque |
| `StockReserved` | inventory | order, payment | Atualiza o pedido e inicia a cobrança |
| `StockRejected` | inventory | order | Cancela o pedido |
| `PaymentApproved` | payment | order | Marca como pago e confirma |
| `PaymentDeclined` | payment | order, inventory | Cancela o pedido e libera o estoque |
| `OrderConfirmed` | order | notification | Avisa o cliente |
| `OrderCancelled` | order | inventory, notification | Libera o estoque, se ainda reservado, e avisa o cliente |

Após uma recusa, o `inventory-service` recebe `PaymentDeclined` e `OrderCancelled`. A liberação é por pedido e acontece uma única vez, mesmo com os dois eventos.

Todo evento tem `eventId`, `eventVersion`, `occurredAt` e `orderId`. O contrato completo de cada um vai para `.docs/events.md`, criado com o primeiro evento por `/create-event`.

## Outbox

1. O caso de uso grava a mudança de estado e o evento na tabela `outbox`, na mesma transação.
2. Um publicador lê os eventos pendentes, em ordem, e envia ao Kafka.
3. Depois da confirmação do Kafka, marca o evento como publicado.

Se o serviço cair entre os passos 2 e 3, o evento é enviado de novo. Por isso todo consumidor é idempotente. A linha também guarda o `traceparent`, restaurado na publicação para não quebrar o trace.

## Consumidor

1. Converte a mensagem e valida.
2. Na mesma transação, grava o `eventId` em `processed_events` e aplica o efeito.
3. Se o `eventId` já existir, ignora.

Erro temporário vai para retry com espera crescente. Mensagem inválida vai direto para o dead-letter topic.

## Concorrência no estoque

A reserva usa uma atualização condicional no banco (`available >= quantidade`), para que dois pedidos não levem o último item. A reserva de vários itens é feita em uma única transação e sempre na mesma ordem de produto, para evitar deadlock.

## Padrões no código

| Padrão | Onde |
| --- | --- |
| Ports and Adapters | Estrutura de cada serviço |
| Repository | `OrderRepository` como porta, JPA como adapter |
| Factory method | `Order.create(...)` nunca cria um pedido inválido |
| Strategy | `PaymentProcessor`, com cartão, Pix e boleto |
| Domain events | `OrderCreated`, `OrderCancelled` como `record` |

Use um padrão somente quando ele resolver um problema presente no código.

## Pontos a resolver nas specs

- [ ] Um `PaymentApproved` pode chegar depois do cancelamento por tempo esgotado. É preciso definir o estorno, ou o cliente paga por um pedido cancelado.
- [ ] Um `StockReserved` pode chegar depois do cancelamento. A reserva precisa ser liberada e a cobrança, evitada.
- [ ] De onde o `payment-service` obtém o valor: do próprio `StockReserved` ou guardando dados de `OrderCreated`?
- [ ] Os nomes dos tópicos e a quantidade de partições.
