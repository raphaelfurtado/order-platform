# Desenvolvimento

> Os comandos marcados com (planejado) ainda não existem.

## Stack

| Área | Escolha |
| --- | --- |
| Linguagem | Java 25 (LTS) |
| Framework | Spring Boot 4.2 |
| Build | Maven, pelo wrapper |
| Banco | PostgreSQL, Flyway, Spring Data JPA |
| Mensageria | Apache Kafka (KRaft), Spring Kafka |
| Observabilidade | Micrometer, Prometheus, Grafana, OpenTelemetry, Tempo, Loki |

Antes de usar uma API do Spring Boot 4, confira a documentação da versão: muitos exemplos na internet são do Boot 3.

## Preparar o ambiente

1. Instale o JDK 25 (recomendado; o 26 também é aceito) e confira com `java -version`.
2. Instale o Docker Desktop e deixe-o em execução.
3. Copie `.env.example` para `.env`. O Compose e o serviço leem o mesmo arquivo.

Não é preciso instalar Maven, PostgreSQL ou Kafka.

## Comandos

| Ação | Comando |
| --- | --- |
| Subir tudo | `docker compose up -d --build --wait` |
| Subir só o banco e o Kafka, para rodar o serviço pela IDE | `docker compose up -d postgres kafka` |
| Subir com monitoramento (planejado) | `docker compose --profile observability up -d` |
| Compilar e testar tudo | `./mvnw verify` |
| Testar um serviço, sem Docker | `./mvnw -pl order-service test` |
| Executar um serviço | `./mvnw -pl order-service spring-boot:run` |

Fora do Docker, o serviço aceita conexões somente da própria máquina (`server.address`), porque a API ainda não tem autenticação. A imagem Docker escuta em todas as interfaces do container, e o Compose publica a porta só em `127.0.0.1`.

No PowerShell, use `.\mvnw.cmd` no lugar de `./mvnw`.

Com 16 GB de RAM, suba o monitoramento somente quando precisar e rode pela IDE apenas o serviço em que estiver trabalhando.

## Kafka local

Dentro do Compose, os serviços usam `kafka:19092`. Fora do Docker, usam `127.0.0.1:9092`, ou a porta definida em `KAFKA_PORT`. Sem o Kafka, o serviço inicia e aceita pedidos: os eventos esperam na tabela `outbox`, e cada tentativa com falha gera um log `WARN`.

O comando para ver os eventos está no [README](../README.md#events). `docker compose down -v` apaga os dados do banco e do Kafka.

Nos testes com `@IntegrationTest`, a publicação automática fica desligada (`outbox.scheduling-enabled=false`), para o teste decidir quando publicar.

## Produtos de exemplo

Ficam em `db/sample-data` e são carregados somente no Docker Compose e nos testes, por `SPRING_FLYWAY_LOCATIONS`. Sem isso, a tabela de produtos de um banco novo começa vazia e todo pedido é recusado. Um banco que já os recebeu continua com eles, e o serviço inicia normalmente com ou sem essa configuração.

Para usá-los ao rodar o serviço fora do Docker, defina no terminal ou na IDE `SPRING_FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/sample-data`.

## Convenções

- Pacotes por serviço, com `domain`, `application` e `adapter`.
- Casos de uso terminam em `UseCase` (porta) e `Service` (implementação).
- Testes sem Docker terminam em `Test`; testes com Testcontainers, em `IT`.
- Listeners terminam em `Listener`; entidades JPA, em `JpaEntity`.
- Migrações: `V1__create_orders.sql`, com número crescente por serviço.
- Injeção por construtor, sem `@Autowired` em campo.
- Comentário explica o motivo, não o que o código já diz.

## Git

- Branch: `feat/create-order`, `fix/stock-release`, `docs/readme`.
- Commit no padrão Conventional Commits, em português e no imperativo: `feat(order): cria endpoint de pedidos`. Use `/commit-push`.
- Commits pequenos, cada um compilando e com testes passando.
- Um PR por spec, com link para ela.

## Pronto para o PR

- [ ] `./mvnw verify` passou.
- [ ] Todos os critérios de aceite foram verificados.
- [ ] Documentos afetados foram atualizados.
- [ ] `/review-pr` não encontrou bloqueio.
