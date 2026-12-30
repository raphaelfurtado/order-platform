# Arquitetura

Microsserviços orientados a eventos, com arquitetura hexagonal dentro de cada serviço principal. Este documento descreve a arquitetura planejada; os serviços são criados ao longo das etapas.

## Visão geral

```mermaid
flowchart LR
    C[Cliente] -->|REST| O[order-service]
    O <--> K[(Kafka)]
    I[inventory-service] <--> K
    P[payment-service] <--> K
    K --> N[notification-service]
    O --- DO[(orders)]
    I --- DI[(inventory)]
    P --- DP[(payments)]
    N --- DN[(notifications)]
```

| Serviço | Responsabilidade | Etapa |
| --- | --- | --- |
| `order-service` | API de pedidos, status do pedido e tempo limite | 1 |
| `inventory-service` | Reserva e liberação de estoque | 2 |
| `payment-service` | Cobrança simulada | 3 |
| `notification-service` | Aviso ao cliente | 3 |

O banco do `notification-service` guarda os eventos já processados, para não notificar duas vezes.

## Comunicação

- **De fora para dentro:** REST, apenas para o cliente da API.
- **Entre serviços:** somente eventos no Kafka. Nenhum serviço chama outro por HTTP.
- **Consistência:** eventual. Um pedido recém-criado ainda não tem estoque reservado, e a API mostra o status atual.

Os eventos e a saga estão em [DESIGN.md](DESIGN.md).

## Estrutura do repositório

```text
order-platform/
├── order-service/
├── inventory-service/
├── payment-service/
├── notification-service/
├── compose.yaml
├── infra/                Prometheus, Grafana, Terraform
├── .github/workflows/
└── .docs/ .specs/ .plans/ .adrs/ .claude/
```

## Dentro de um serviço

```text
order-service/
├── domain/               Order, OrderItem, OrderStatus
├── application/
│   ├── port/in/          CreateOrderUseCase, CancelOrderUseCase
│   ├── port/out/         OrderRepository, OrderEvents
│   └── service/          CreateOrderService
└── adapter/
    ├── in/web/           OrderController, DTOs, tratamento de erros
    ├── in/kafka/         StockReservedListener, PaymentDeclinedListener
    ├── out/persistence/  entidades JPA, adapter do repositório
    └── out/messaging/    gravação e publicação do Outbox
```

| Camada | Contém | Pode depender de |
| --- | --- | --- |
| `domain` | Regras de negócio | Apenas Java |
| `application` | Casos de uso e portas | `domain` |
| `adapter` | Web, Kafka, banco | `application` e `domain` |

- A transação começa no caso de uso. Usar `@Transactional` do Spring em `application/service` é aceito; em `domain`, não.
- Entidades JPA e DTOs são convertidos no adapter e não chegam ao domínio.
- `notification-service` não usa essa estrutura completa: é um listener e um enviador.

## Observabilidade

Cada serviço expõe métricas para o Prometheus, envia traces por OpenTelemetry ao Tempo e logs estruturados ao Loki. Tudo é consultado no Grafana, e o mesmo trace acompanha o pedido pelos quatro serviços.

## Decisões principais

| Decisão | Motivo | Custo |
| --- | --- | --- |
| Arquitetura hexagonal | Regras testáveis sem Spring nem Docker | Mais classes e conversões |
| Um banco por serviço | Serviços independentes | Sem transação entre serviços |
| Saga coreografada | Simples para quatro serviços | O fluxo completo não está em um só lugar |
| Transactional Outbox | Nenhum evento se perde | Pequeno atraso e uma tabela a mais |

Registre cada uma com `/create-adr` quando for implementada. O Outbox está na [ADR-001](../.adrs/001-outbox-com-publicacao-periodica-e-topico-unico.md).
