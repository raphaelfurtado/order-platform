# 003 - Publicar o evento OrderCreated

- **Spec:** `003-publicar-order-created`
- **Status:** concluída
- **Data:** 2026-12-30

## Contexto

Depende da spec `002-criar-e-consultar-pedidos`, já concluída. Hoje o `order-service` grava o pedido em `CREATED` e nenhum outro serviço fica sabendo. A transação fica em `CreateOrderService`, e as tabelas estão na migração `V1__create_orders.sql`.

Esta entrega inicia a etapa 2 e traz o Kafka para o projeto. O desenho do Outbox e a lista de eventos estão em `.docs/DESIGN.md`, e as regras de mensageria, em `.docs/RULES.md`. O contrato segue a skill `create-event`.

Ainda não existe consumidor: o `inventory-service` chega na spec 004.

## Necessidade de negócio

A loja precisa que cada pedido registrado siga para a reserva de estoque sem depender de alguém avisar. Se o aviso se perder, o cliente fica com um pedido parado para sempre. Se a mensageria estiver fora do ar, a loja não pode deixar de vender.

Com esta entrega, todo pedido criado gera um aviso que chega ao Kafka, mesmo depois de uma falha. Sem ela, a reserva de estoque, o pagamento e a notificação não podem começar.

## Escopo

### Dentro do escopo

- Kafka no ambiente local e nos testes.
- Evento `OrderCreated`, com contrato documentado.
- Gravação do evento no Outbox e publicação no tópico `order.events`.
- Reenvio automático depois de uma falha.
- Limpeza dos eventos publicados há mais de 7 dias.
- Comando documentado para ver os eventos no terminal.

### Fora do escopo

- Consumir o evento, reservar estoque e criar o `inventory-service` (spec 004).
- Mudar o status do pedido e publicar outros eventos (spec 005 e etapa 3).
- Retry de consumo, dead-letter topic e tabela `processed_events`, que pertencem a quem consome.
- Tracing, `traceparent` no Outbox, métricas e painéis (etapa 4).
- Interface web para o Kafka.
- Autenticação e criptografia no Kafka: ele só é acessível na própria máquina.

## O que fazer

- Subir o Kafka em modo KRaft, com um nó, pelo `compose.yaml`, com versão de imagem fixa, verificação de saúde, memória limitada a 1 GB e porta publicada somente em `127.0.0.1`, configurável no `.env`, com 9092 como padrão. Um `.env` antigo, sem a nova variável, continua funcionando.
- Guardar os dados do Kafka em um volume do Docker, para que os eventos sobrevivam à recriação do container.
- Permitir que o serviço use esse Kafka tanto no Compose quanto executado pela IDE, fora do Docker.
- Disponibilizar o tópico `order.events` com 3 partições e retenção de 30 dias, sem passo manual, mesmo que o Kafka só fique disponível depois do serviço.
- Gravar um `OrderCreated` no Outbox na mesma transação que cria o pedido.
- Publicar os eventos pendentes em JSON, com a chave `orderId`, e marcá-los como publicados somente depois da confirmação do Kafka.
- Manter a ordem de publicação dos eventos de um mesmo pedido, inclusive com mais de uma instância do serviço.
- Aceitar pedidos e iniciar o serviço normalmente com o Kafka fora do ar, e publicar os pendentes quando ele voltar. No Compose, o `order-service` não espera pelo Kafka para iniciar.
- Depois de uma falha de publicação, aumentar a espera entre as tentativas até o máximo de 30 segundos, e voltar ao intervalo normal após um sucesso.
- Registrar um único log `WARN` por tentativa com falha, com a quantidade de eventos pendentes.
- Apagar automaticamente os eventos publicados há mais de 7 dias, sem apagar os pendentes.
- Impedir, por teste de arquitetura, que `application` use Kafka. Hoje a regra só cobre `domain`.
- Documentar o contrato em `.docs/events.md` e o comando para ver os eventos no `README.md`.
- Registrar em uma ADR a escolha do Outbox com publicação periódica e do tópico único por serviço.
- Atualizar `ARCHITECTURE.md`, `DESIGN.md`, `DEVELOPMENT.md` e `AGENTS.md` no que mudar.

### Contrato do evento

| Campo | Conteúdo |
| --- | --- |
| `eventId` | UUID do evento, igual em todos os reenvios |
| `eventType` | `OrderCreated` |
| `eventVersion` | `1` |
| `occurredAt` | Instante de criação do pedido, em UTC |
| `orderId` | UUID do pedido, também usado como chave no Kafka |
| `items` | Lista com `productId` e `quantity` de cada item |

## O que não fazer

- Não chamar o Kafka dentro da transação nem durante a requisição de criação do pedido.
- Não incluir cliente, nomes de produtos ou preços no evento.
- Não usar CDC (Debezium), Schema Registry ou Avro.
- Não criar biblioteca de eventos compartilhada entre serviços.
- Não importar Spring ou Kafka em `domain`, nem Kafka em `application`.
- Não alterar a migração `V1` nem o contrato da API REST.
- Não simular o Kafka nos testes de integração: usar Testcontainers.

## Critérios de aceite

| ID | Critério verificável | Como verificar |
| --- | --- | --- |
| CA-01 | Dado o `.env` criado a partir do `.env.example`, quando `docker compose up -d --build --wait` é executado, então PostgreSQL, Kafka e `order-service` ficam `healthy` | Comando e `docker compose ps` |
| CA-02 | Dado o ambiente do Compose no ar, quando a porta do Kafka é consultada, então ela está publicada somente em `127.0.0.1` | `docker compose ps` |
| CA-03 | Dado o Kafka no ar, quando o container é inspecionado, então o limite de memória é 1 GB | `docker stats --no-stream` |
| CA-04 | Dado o Kafka disponível, quando um pedido com 2 itens é criado, então em até 5 segundos existe em `order.events` uma única mensagem com o `orderId` dele | Teste de integração com Kafka e PostgreSQL |
| CA-05 | Dada a mensagem publicada, quando é lida, então a chave é o `orderId` e o JSON tem exatamente os campos do contrato, com o produto e a quantidade de cada item | Teste de integração com Kafka e PostgreSQL |
| CA-06 | Dado um pedido rejeitado por produto inexistente, quando a resposta 400 é enviada, então não há evento no Outbox | Teste de integração com PostgreSQL |
| CA-07 | Dada uma falha ao gravar o evento no Outbox, quando o pedido é enviado, então nem o pedido nem o evento ficam no banco | Teste de integração com PostgreSQL |
| CA-08 | Dada uma solicitação repetida com a mesma `Idempotency-Key`, quando a segunda resposta 201 é enviada, então existe um único evento para o pedido | Teste de integração com PostgreSQL |
| CA-09 | Dado o Kafka fora do ar, quando um pedido é criado, então a resposta é 201 em até 2 segundos e o evento fica pendente | Teste de integração com o container do Kafka suspenso |
| CA-10 | Dados 3 eventos pendentes por falta do Kafka, quando ele volta, então os 3 são publicados em até 60 segundos, sem reiniciar o serviço | Teste de integração que suspende e retoma o container do Kafka, sem trocar a porta |
| CA-11 | Dado o Kafka fora do ar, quando o serviço inicia, então `/actuator/health` responde `UP` | `docker compose stop kafka`, `docker compose restart order-service` e consulta ao endpoint |
| CA-12 | Dado um serviço iniciado sem Kafka, quando o Kafka fica disponível, então `order.events` existe com 3 partições em até 60 segundos | `docker compose up -d postgres order-service`, depois `docker compose up -d kafka` e `kafka-topics.sh --describe` |
| CA-13 | Dado um evento enviado ao Kafka e não marcado como publicado, quando o publicador roda de novo, então a nova mensagem tem o mesmo `eventId` | Teste de integração que falha entre o envio e a marcação |
| CA-14 | Dados 50 eventos pendentes e o Kafka disponível, quando dois publicadores rodam ao mesmo tempo, então o tópico recebe 50 mensagens com `eventId` diferentes | Teste de integração com dois publicadores simultâneos |
| CA-15 | Dados 3 eventos pendentes do mesmo pedido, quando dois publicadores rodam ao mesmo tempo, então chegam ao tópico na ordem em que foram gravados | Teste de integração que grava os eventos no Outbox |
| CA-16 | Dado o Kafka fora do ar e 2 eventos pendentes, quando a publicação falha, então há um log `WARN` com a quantidade 2 e sem `customerId` | Teste de integração com captura de log |
| CA-17 | Dados um evento publicado há 8 dias, um publicado há 6 e um pendente há 8, quando a limpeza roda, então só o primeiro é apagado | Teste de integração com PostgreSQL e relógio fixo |
| CA-18 | Dado um banco com pedidos criados antes desta entrega, quando o serviço inicia, então a migração é aplicada, os pedidos continuam iguais e nenhum evento é criado para eles | Teste de integração que migra a partir da `V1` |
| CA-19 | Dada uma classe de `application` que usa Kafka, quando a regra de arquitetura é avaliada, então ela acusa violação | Teste ArchUnit |
| CA-20 | Dado um pedido criado pelo Swagger, quando o comando do `README.md` é executado, então o evento aparece no terminal | Validação manual com o Compose |
| CA-21 | Dado `.docs/events.md`, quando o exemplo de `OrderCreated` é comparado com um evento publicado, então os campos são os mesmos | Teste que lê o exemplo do documento |
| CA-22 | Dada a pasta `.adrs/`, quando é consultada, então há uma ADR aceita sobre o Outbox e o tópico único | Leitura do arquivo |
| CA-23 | Dados PostgreSQL e Kafka no Compose e o serviço executado fora do Docker, quando um pedido é criado, então o evento aparece em `order.events` | `docker compose up -d postgres kafka`, `./mvnw -pl order-service spring-boot:run` e o comando do `README.md` |
| CA-24 | Dado um `.env` sem a variável da porta do Kafka, quando `docker compose up -d --wait` é executado, então os três containers ficam `healthy` e o Kafka usa a porta 9092 | Comando com um `.env` anterior a esta entrega |
| CA-25 | Dado um evento publicado, quando `docker compose down` e `docker compose up -d --wait` são executados, então o evento continua em `order.events` | Comandos e leitura do tópico pelo comando do `README.md` |
| CA-26 | Dado o Kafka fora do ar, quando a publicação falha seguidas vezes, então a espera entre as tentativas cresce, nunca passa de 30 segundos e volta ao intervalo normal após um sucesso | Teste unitário do cálculo da espera e do retorno ao normal |
| CA-27 | Dado o tópico `order.events` criado pelo serviço, quando sua configuração é consultada, então a retenção é de 30 dias | Teste de integração com Kafka |

## Decisões e premissas

- **Decisão/premissa:** o evento leva somente os itens, com produto e quantidade. Confirmado pelo usuário.
  - **Motivo:** é o que a reserva de estoque precisa, e um campo opcional novo é compatível.
  - **Impacto se mudar:** altera o contrato, CA-05 e CA-21.
- **Decisão/premissa:** todos os eventos do `order-service` vão para o tópico `order.events`. Confirmado pelo usuário.
  - **Motivo:** o Kafka garante a ordem dentro de uma partição; em tópicos separados, o cancelamento poderia ser lido antes da criação.
  - **Impacto se mudar:** os consumidores precisariam tratar eventos fora de ordem.
- **Decisão/premissa:** o campo `eventType` identifica o evento no JSON.
  - **Motivo:** o tópico terá mais de um tipo, e o campo fica visível ao ler a mensagem no terminal.
  - **Impacto se mudar:** altera o contrato e a forma como os consumidores escolhem o que tratar.
- **Decisão/premissa:** eventos publicados são apagados depois de 7 dias, com uma limpeza por dia. Confirmado pelo usuário.
  - **Motivo:** a tabela não cresce sem parar, e sobra tempo para investigar problemas.
  - **Impacto se mudar:** ajuste de CA-17.
- **Decisão/premissa:** a entrega é "pelo menos uma vez": uma falha entre o envio e a marcação repete o evento.
  - **Motivo:** o banco e o Kafka não compartilham transação. Os consumidores serão idempotentes, pelo `eventId`.
  - **Impacto se mudar:** exigiria outra arquitetura de publicação.
- **Decisão/premissa:** a publicação é tentada sem limite, e um evento que falha segura os seguintes.
  - **Motivo:** preserva a ordem e nunca descarta um pedido. O evento é pequeno e gerado pelo próprio serviço, então uma falha definitiva é improvável.
  - **Impacto se mudar:** seria preciso definir o destino dos eventos que falham.
- **Decisão/premissa:** o Kafka guarda os eventos por 30 dias. Incluída depois da revisão do código e confirmada pelo usuário.
  - **Motivo:** o padrão do Kafka é 7 dias, o mesmo prazo da limpeza do Outbox. Um consumidor parado por mais tempo perderia o evento sem deixar cópia para reenviar.
  - **Impacto se mudar:** ajuste de CA-27. Um tópico que já existe precisa ser alterado à parte.
- **Decisão/premissa:** os dados do Kafka ficam em um volume, e a espera entre tentativas vai até 30 segundos, com um aviso por tentativa. Confirmado pelo usuário.
  - **Motivo:** um evento marcado como publicado não é reenviado, então não pode se perder com o container. A espera crescente evita milhares de avisos iguais.
  - **Impacto se mudar:** ajuste de CA-10, CA-16, CA-25 e CA-26.
- **Decisão/premissa:** o `traceparent` só entra no Outbox na etapa 4, em uma nova migração. Confirmado pelo usuário.
  - **Motivo:** ainda não há tracing, e a coluna ficaria sempre vazia.
  - **Impacto se mudar:** altera a tabela do Outbox.
- **Decisão/premissa:** pedidos criados antes desta entrega não geram evento.
  - **Motivo:** só existem pedidos de teste, em bancos locais.
  - **Impacto se mudar:** seria preciso gerar os eventos retroativos na migração.
- **Decisão/premissa:** 3 partições e uma réplica.
  - **Motivo:** permite até 3 consumidores em paralelo, e o ambiente local tem um único nó.
  - **Impacto se mudar:** aumentar as partições depois muda a partição de cada pedido e pode afetar a ordem.
- **Decisão/premissa:** o Kafka funciona no ambiente local com 1 GB de memória.
  - **Motivo:** o computador de desenvolvimento tem pouca memória livre. Em um teste com a imagem `apache/kafka:4.4.0` e poucas mensagens, o uso ficou em cerca de 320 MB. A imagem reserva até 1 GB só para a JVM, então esse valor precisa ser reduzido para 512 MB, que também funcionou.
  - **Impacto se mudar:** ajuste do limite no `compose.yaml` e de CA-03.

## Pontos em aberto

Nenhum.

## Resultado esperado

Ao criar um pedido, o evento `OrderCreated` aparece em `order.events` em poucos segundos e pode ser visto por um comando no terminal. Se o Kafka estiver fora do ar, a loja continua aceitando pedidos, e os eventos são enviados quando ele volta. O projeto fica pronto para o `inventory-service` reservar o estoque na spec 004.
