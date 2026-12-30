# Plano 003 - Publicar o evento OrderCreated

Spec: [003-publicar-order-created](../.specs/003-publicar-order-created.md)

## Passos

- [x] 1. Testes e esqueleto que compila, com os testes falhando
- [x] 2. Domínio e caso de uso: `OrderCreated`, porta `OrderEvents` e regra de arquitetura (CA-19)
- [x] 3. Migração `V2`, gravação no Outbox e limpeza (CA-06 a CA-08, CA-17, CA-18)
- [x] 4. Publicação, tópico e contrato (CA-05, CA-13 a CA-15, CA-21)
- [x] 5. Agendamento, espera crescente e recuperação (CA-04, CA-09, CA-10, CA-16, CA-26)
- [x] 6. Kafka no Compose (CA-01 a CA-03, CA-11, CA-12, CA-20, CA-23 a CA-25)
- [x] 7. ADR, documentos e verificação completa (CA-22)

## Escolhas de implementação

- **Um publicador por vez:** bloqueio consultivo do PostgreSQL (`pg_try_advisory_xact_lock`), que termina com a transação. `SKIP LOCKED` não serviria, porque quebraria a ordem.
- **Falha no meio de um lote:** os eventos já enviados continuam marcados, e a próxima tentativa começa pelo que falhou.
- **Tópico:** criado antes da primeira publicação e conferido de novo depois de uma falha. O `KafkaAdmin` do Spring só tentaria uma vez, ao iniciar.
- **Logs:** os avisos do cliente Kafka foram silenciados, porque se repetem a cada reconexão. A causa da falha aparece no `WARN` do `OutboxScheduler`.
- **Testes:** `outbox.scheduling-enabled=false` desliga a publicação automática. Só `OutboxRecoveryIT` roda com ela ligada.

## Resultado dos critérios

Verificação em 2026-12-30: `./mvnw verify` com 99 testes, sem falhas (58 sem Docker e 41 com PostgreSQL real, 9 deles também com Kafka real).

| ID | Verificação |
| --- | --- |
| CA-01 | Ambiente novo, com volumes próprios e o `.env.example`: os três containers `healthy` |
| CA-02 | `docker compose ps`: `127.0.0.1:9092` |
| CA-03 | `docker stats`: 258 MB usados, limite de 1 GB |
| CA-04, CA-09, CA-10, CA-16 | `OutboxRecoveryIT`; no Compose, o evento pendente foi publicado 10 s depois de o Kafka voltar |
| CA-05, CA-13, CA-14, CA-15, CA-21 | `OutboxPublisherIT` |
| CA-06, CA-07, CA-08, CA-17 | `OutboxIT` |
| CA-11 | Kafka parado e serviço reiniciado: `UP` |
| CA-12 | Ambiente novo: tópico com 3 partições 21 s depois de o Kafka iniciar; partições também em `OutboxPublisherIT` |
| CA-18 | `DefaultMigrationsIT`; no Compose, os 5 pedidos antigos não geraram evento |
| CA-19 | `ArchitectureTest` |
| CA-20 | Pedido criado pelo Swagger com navegador automatizado e lido pelo comando do README |
| CA-22 | ADR-001 |
| CA-23 | `spring-boot:run` na porta 8081, com PostgreSQL e Kafka do Compose |
| CA-24 | `.env` sem `KAFKA_PORT`: os três containers `healthy`, porta 9092 |
| CA-25 | `docker compose down` e `up`: o evento continuou no tópico |
| CA-26 | `PublishBackoffTest` |
| CA-27 | `OutboxPublisherIT` |

Os testes rápidos e os de `OutboxIT` foram vistos falhando antes da implementação. Os que usam Kafka não chegaram a rodar nessa fase; em uma cópia com quatro defeitos propositais (sem bloqueio, prazo de limpeza, partições e nome de campo), os testes relacionados falharam.

## Correções após a revisão

| Problema | Correção | Teste |
| --- | --- | --- |
| Um evento não lido em 7 dias sumia do Kafka e do Outbox | Retenção de 30 dias no tópico (CA-27) | `OutboxPublisherIT` |
| Com o banco fora do ar, o aviso do publicador dava lugar a um erro genérico | O aviso sai com `pending=unknown` | `OutboxSchedulerTest` |
| O aviso não dizia qual evento travou a fila | O aviso traz a mensagem do erro, com o `eventId`, e a causa | `OutboxSchedulerTest` |
| Faltava testar a falha no meio de um lote e o lote cheio | Testes novos; o código já estava correto | `OutboxPublisherTest` |

Também foi verificado, com o serviço real, que a publicação volta sozinha depois de uma queda do banco.
