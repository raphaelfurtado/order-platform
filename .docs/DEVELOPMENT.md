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
| Subir só o banco, para rodar o serviço pela IDE | `docker compose up -d postgres` |
| Subir com monitoramento (planejado) | `docker compose --profile observability up -d` |
| Compilar e testar tudo | `./mvnw verify` |
| Testar um serviço, sem Docker | `./mvnw -pl order-service test` |
| Executar um serviço | `./mvnw -pl order-service spring-boot:run` |

No PowerShell, use `.\mvnw.cmd` no lugar de `./mvnw`.

Com 16 GB de RAM, suba o monitoramento somente quando precisar e rode pela IDE apenas o serviço em que estiver trabalhando.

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
- Commit no padrão Conventional Commits, em inglês: `feat(order): create order endpoint`.
- Commits pequenos, cada um compilando e com testes passando.
- Um PR por spec, com link para ela.

## Pronto para o PR

- [ ] `./mvnw verify` passou.
- [ ] Todos os critérios de aceite foram verificados.
- [ ] Documentos afetados foram atualizados.
- [ ] `/review-pr` não encontrou bloqueio.
