# ADR-001: Publicar eventos por um Outbox lido periodicamente, em um tópico por serviço

- **Status:** aceita
- **Data:** 2026-12-30

## Contexto

O `order-service` precisa gravar o pedido no PostgreSQL e avisar os outros serviços pelo Kafka. Não existe uma transação que cubra os dois. Se o serviço cair entre um e outro, um pedido pode ficar sem aviso e nunca ter o estoque reservado. A loja também precisa continuar vendendo com o Kafka fora do ar.

Os eventos de um pedido precisam ser lidos na ordem em que aconteceram: um cancelamento não pode ser tratado antes da criação.

## Decisão

1. O evento é gravado na tabela `outbox`, na mesma transação do pedido.
2. O próprio serviço lê a tabela periodicamente, envia os eventos em ordem e só os marca como publicados depois da confirmação do Kafka.
3. Um bloqueio no PostgreSQL permite um único publicador por vez, mesmo com várias instâncias.
4. Todos os eventos do serviço vão para um tópico, `order.events`, com `orderId` como chave.

## Alternativas consideradas

- **Enviar ao Kafka direto do caso de uso:** perde o aviso se o serviço cair depois do commit, e faz a criação do pedido depender do Kafka.
- **CDC com Debezium:** lê o log do banco e tem atraso menor, mas acrescenta mais um componente para operar e muita memória no ambiente local.
- **Um tópico por tipo de evento:** o Kafka só garante a ordem dentro de uma partição, então a criação e o cancelamento do mesmo pedido poderiam ser lidos fora de ordem.

## Consequências

- **Ganhos:** nenhum evento se perde, os pedidos são aceitos sem o Kafka e a ordem por pedido é mantida.
- **Custos:** há um pequeno atraso até a publicação. Um evento pode ser enviado mais de uma vez, então todo consumidor precisa ignorar repetidos. Um evento que falha segura os seguintes. Cada consumidor recebe todos os tipos de evento do serviço e ignora os que não usa.
- **Rever se:** o volume passar do que um publicador consegue enviar ou o atraso deixar de ser aceitável.
