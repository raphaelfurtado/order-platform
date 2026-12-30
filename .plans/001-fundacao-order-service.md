# Plano 001 - Fundação do order-service

Spec: [001-fundacao-order-service](../.specs/001-fundacao-order-service.md)

## Passos

- [x] 1. Repositório Git local, `.gitignore`, `.gitattributes` e Maven wrapper (CA-09, CA-15)
- [x] 2. `pom.xml` raiz e módulo `order-service`, com os testes de saúde e arquitetura falhando
- [x] 3. Verificação de saúde com banco e Actuator restrito (CA-04, CA-08)
- [x] 4. Regras de arquitetura com ArchUnit (CA-05, CA-06)
- [x] 5. Dockerfile, `compose.yaml` e `.env.example` (CA-02, CA-03, CA-07, CA-16)
- [x] 6. README e `.docs/DEVELOPMENT.md` (CA-12)
- [x] 7. Workflow do GitHub Actions (CA-10, CA-11, CA-13, CA-14)
- [x] 8. Verificação completa (CA-01) e, após confirmação do usuário, commit, repositório no GitHub e push

## Escolhas de implementação

- Pacote base `io.github.raphaelfurtado.orderplatform.order`.
- Testes sem Docker terminam em `Test` e rodam em `mvnw test`; testes com Testcontainers terminam em `IT` e rodam em `mvnw verify`.
- `spring-boot-starter-jdbc` basta para a conexão; o JPA entra com a primeira entidade, na spec 002.
- As portas do Compose são publicadas somente em `127.0.0.1`.

## Resultado dos critérios

Verificação em 2026-12-29 e 2026-12-30, com JDK 26.0.1 e Docker 29.9.3 no computador e JDK 25 no CI.

| ID | Resultado |
| --- | --- |
| CA-01 | Atendido: `.\mvnw.cmd clean verify` em um clone novo, pelo PowerShell |
| CA-02 | Atendido: 200 e `UP` |
| CA-03 | Atendido: 503 e `DOWN` em 30,6 s; voltou a 200 com o banco religado |
| CA-04 | Atendido: `ActuatorEndpointsIT` |
| CA-05 | Atendido: `ArchitectureTest`, visto falhando antes da regra |
| CA-06 | Atendido: `ArchitectureTest`, visto falhando antes da regra |
| CA-07 | Atendido: UID 10001 |
| CA-08 | Atendido: `ActuatorEndpointsIT` e `curl`, 404 |
| CA-09 | Atendido |
| CA-10 | Atendido: [execução da main](https://github.com/raphaelfurtado/order-platform/actions/runs/52757208005), 6 testes |
| CA-11 | Atendido: [execução com teste quebrado](https://github.com/raphaelfurtado/order-platform/actions/runs/52757227832) falhou no job `test` |
| CA-12 | Atendido: passos do README em um clone novo, 200 e `UP` |
| CA-13 | Atendido: job `image` da [execução da main](https://github.com/raphaelfurtado/order-platform/actions/runs/52757208005) |
| CA-14 | Atendido: [execução com Dockerfile quebrado](https://github.com/raphaelfurtado/order-platform/actions/runs/52757238124) falhou no job `image` |
| CA-15 | Atendido: `w/lf` com `core.autocrlf=true` |
| CA-16 | Atendido: `127.0.0.1:5433` |
