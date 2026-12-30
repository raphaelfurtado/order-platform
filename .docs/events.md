# Eventos

Contratos dos eventos publicados no Kafka. O desenho do Outbox e a lista completa de eventos planejados estão em [DESIGN.md](DESIGN.md).

## Regras comuns

- A mensagem é um JSON, e a chave é o `orderId`. Eventos do mesmo pedido chegam na ordem em que aconteceram.
- Todo evento tem `eventId`, `eventType`, `eventVersion`, `occurredAt` (UTC) e `orderId`.
- **Um evento pode chegar mais de uma vez**, com o mesmo `eventId`. Quem consome precisa ignorar os repetidos.
- Quem consome ignora campos e tipos de evento desconhecidos. Um campo novo opcional é compatível; remover, renomear ou mudar o tipo exige nova versão.

## Tópicos

| Tópico | Produtor | Partições | Retenção | Eventos |
| --- | --- | --- | --- | --- |
| `order.events` | `order-service` | 3 | 30 dias | `OrderCreated` |

Um consumidor parado por mais tempo que a retenção perde os eventos mais antigos.

## OrderCreated

Um pedido foi registrado e seu estoque pode ser reservado.

- **Versão:** 1
- **Tópico:** `order.events`
- **Produtor:** `order-service`
- **Consumidores:** `inventory-service` (planejado na spec 004)

| Campo | Tipo | Conteúdo |
| --- | --- | --- |
| `eventId` | UUID | Identifica o evento, igual em todos os reenvios |
| `eventType` | texto | `OrderCreated` |
| `eventVersion` | inteiro | `1` |
| `occurredAt` | data e hora em UTC | Instante de criação do pedido |
| `orderId` | UUID | Pedido, também usado como chave |
| `items` | lista | De 1 a 50 itens, sem produto repetido |
| `items[].productId` | UUID | Produto |
| `items[].quantity` | inteiro | Quantidade, de 1 a 100 |

```json
{
  "eventId": "0b0e8c1e-6a0f-4c57-9d3a-3f1f0a6f2b11",
  "eventType": "OrderCreated",
  "eventVersion": 1,
  "occurredAt": "2026-12-30T10:15:30.123456Z",
  "orderId": "5f0c2a5e-7a55-4a0b-8a44-0c8f5d0a9e21",
  "items": [
    {"productId": "11111111-1111-4111-8111-111111111111", "quantity": 2}
  ]
}
```
