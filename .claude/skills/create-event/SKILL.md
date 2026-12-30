---
name: create-event
description: Cria ou altera um evento Kafka de ponta a ponta — contrato, Outbox, consumidor idempotente, retry, dead-letter topic, testes e documentação. Use sempre que um evento for adicionado ou modificado entre os serviços.
argument-hint: "[NomeDoEvento]"
---

# Criar evento Kafka

Evento: $ARGUMENTS

## 1. Defina antes de codificar

Use a spec como fonte. Se faltar algum item, pergunte:

- **Nome:** fato no passado (`OrderCreated`, `StockReserved`), nunca uma ordem (`ReserveStock`).
- **Produtor e consumidores.**
- **Tópico e chave:** a chave é `orderId`, para manter a ordem dos eventos de um pedido.
- **Dados:** somente o que os consumidores precisam, sem dados pessoais desnecessários.
- **Falha:** o que acontece se o evento chegar duas vezes, fora de ordem ou nunca chegar.

## 2. Contrato

- `record` com `eventId`, `eventVersion`, `occurredAt`, `orderId` e os dados do evento. Copie listas com `List.copyOf`.
- Cada serviço tem sua própria cópia do contrato. Não crie biblioteca compartilhada.
- Documente em `.docs/events.md`: nome, versão, tópico, chave, produtor, consumidores e um exemplo JSON.

**Ao alterar um evento existente:** campo novo opcional é compatível. Remover, renomear ou mudar o tipo exige nova versão e um período em que os consumidores aceitam as duas.

## 3. Produtor

- O domínio gera o evento e a porta de saída o recebe; `domain` não conhece Kafka.
- Grave no Outbox na mesma transação da mudança de estado, incluindo o `traceparent` a partir da etapa 4, quando houver tracing.
- Nunca chame o Kafka diretamente do caso de uso.

## 4. Consumidor

- O listener é um adapter de entrada: converte a mensagem e chama um caso de uso.
- Grave o `eventId` processado na mesma transação do efeito. Se já existir, ignore.
- Rejeite transições de status inválidas.
- Erro temporário vai para retry com espera crescente. Erro permanente (mensagem inválida) vai direto para o dead-letter topic.
- Consumidores ignoram campos desconhecidos.

## 5. Testes

Com Testcontainers (Kafka e PostgreSQL reais):

- [ ] o evento é publicado após o commit e não é publicado após rollback;
- [ ] o consumidor aplica o efeito esperado;
- [ ] o mesmo evento entregue duas vezes tem efeito uma única vez;
- [ ] mensagem inválida vai para o dead-letter topic sem bloquear as próximas;
- [ ] evento fora de ordem não corrompe o estado.

## Entrega

Informe o contrato final, os arquivos criados, os testes executados com o resultado e o que ficou pendente.
