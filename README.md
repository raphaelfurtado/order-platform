# Order Platform

Sistema de pedidos de loja virtual em microsserviços Java que conversam por Kafka. Projeto de portfólio, construído em etapas.

**Estado atual:** fundação do `order-service`, com conexão ao PostgreSQL e verificação de saúde. A API de pedidos é a próxima entrega.

## Stack atual

Java 25, Spring Boot 4.2, PostgreSQL 18, Docker Compose, JUnit, Testcontainers, ArchUnit e GitHub Actions.

## Como executar

Pré-requisitos: Git e Docker com Docker Compose.

1. Clone o repositório e entre na pasta.
2. Crie o arquivo de configuração local:

   ```bash
   cp .env.example .env
   ```

3. Suba o banco e o serviço:

   ```bash
   docker compose up -d --build --wait
   ```

4. Abra <http://localhost:8080/actuator/health>. A resposta esperada é `"status":"UP"`.

Se a porta 8080 ou 5433 já estiver em uso, altere `ORDER_SERVICE_PORT` ou `POSTGRES_PORT` no `.env`.

Para parar, use `docker compose down`. Os dados do banco são mantidos.

## Como testar

Pré-requisitos: JDK 25 ou 26 e Docker em execução. Não é preciso instalar o Maven.

```bash
./mvnw verify
```

No PowerShell, use `.\mvnw.cmd verify`. Para rodar somente os testes que não usam Docker, use `./mvnw test`.

## Documentação

- [Arquitetura](.docs/ARCHITECTURE.md)
- [Negócio](.docs/BUSINESS.md)
- [Desenvolvimento](.docs/DEVELOPMENT.md)
- [Testes](.docs/QA.md)
- [Specs](.specs/)
