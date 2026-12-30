# 001 - Fundação do order-service

- **Spec:** `001-fundacao-order-service`
- **Status:** concluída
- **Data:** 2026-12-29

## Contexto

O repositório tem apenas documentação (`.docs/`) e skills (`.claude/skills/`). Não há código, build, containers nem CI. A stack está definida em `.docs/DEVELOPMENT.md` e a estrutura de pastas em `.docs/ARCHITECTURE.md`.

No início desta entrega, a pasta não era um repositório Git. O computador de desenvolvimento tem Docker instalado e Java 26, mas não o JDK 25 previsto na stack.

Nesse computador, a porta 5432 já é usada pelo PostgreSQL de outro projeto, e o Git converte finais de linha para CRLF (`core.autocrlf=true`).

Esta spec vem antes de `002-criar-e-consultar-pedidos`, que adiciona a primeira funcionalidade.

## Necessidade de negócio

O desenvolvedor precisa de uma base que compile, rode e seja testada automaticamente antes de escrever regras de pedido. Quem visita o repositório precisa conseguir executá-lo sem ajuda.

Sem essa base, cada entrega seguinte misturaria configuração com regra de negócio, e problemas de ambiente apareceriam tarde, quando já houvesse quatro serviços para corrigir.

## Escopo

### Dentro do escopo

- Projeto Maven na raiz com o módulo `order-service`.
- Serviço Spring Boot que inicia, conecta ao PostgreSQL e informa sua saúde.
- Docker Compose com PostgreSQL e `order-service`.
- Dockerfile do `order-service`.
- Teste de arquitetura e teste de integração com PostgreSQL real.
- Repositório Git local e repositório público `order-platform` no GitHub.
- CI no GitHub Actions.
- README inicial com instruções de execução.

### Fora do escopo

- Endpoints, tabelas e migrações de pedidos (spec `002-criar-e-consultar-pedidos`).
- Módulos dos outros três serviços.
- Kafka, Prometheus, Grafana, Tempo e Loki.
- Autenticação.
- Publicação de imagens e deploy.

## O que fazer

- Permitir compilar e testar o projeto pelo Maven wrapper, sem Maven instalado.
- Disponibilizar o `order-service` com verificação de saúde que inclui o banco de dados.
- Permitir subir o serviço e o banco com um único comando do Docker Compose.
- Gerar uma imagem do serviço que não execute como root.
- Garantir automaticamente que `domain` não dependa de Spring, JPA ou Kafka e que `application` não dependa de `adapter`.
- Fornecer a configuração por variáveis de ambiente, com `.env.example` e sem segredos no repositório.
- Versionar o projeto em Git, com o repositório público `order-platform` no GitHub.
- Manter o `mvnw` e os scripts com finais de linha LF em qualquer sistema, por meio de `.gitattributes`.
- Publicar o PostgreSQL do Compose na porta 5433 do computador, alterável no `.env`.
- Executar compilação, testes e construção da imagem Docker no GitHub a cada push e pull request.
- Documentar no README os pré-requisitos e como executar e testar.

## O que não fazer

- Não criar módulos, pastas ou containers para etapas futuras.
- Não criar módulo de código compartilhado entre serviços.
- Não usar H2 nem outro banco em memória.
- Não criar endpoint de exemplo; a verificação de saúde é suficiente.
- Não expor endpoints do Actuator além da saúde.
- Não criar o repositório no GitHub nem fazer commit ou push sem confirmação do usuário no momento.
- Não parar nem alterar containers de outros projetos.

## Critérios de aceite

| ID    | Critério verificável | Como verificar |
| ----- | -------------------- | -------------- |
| CA-01 | Dado um clone limpo com JDK 25 ou 26 e Docker em execução, quando a verificação do projeto é executada, então ela termina com `BUILD SUCCESS` | `./mvnw verify` |
| CA-02 | Dado o arquivo `.env` criado a partir de `.env.example`, quando o Compose é iniciado, então `GET /actuator/health` responde 200 com `"status":"UP"` | `docker compose up -d --build` e `curl -i` no endpoint |
| CA-03 | Dado o serviço em execução, quando o PostgreSQL é parado, então, em até 40 segundos, `GET /actuator/health` responde 503 com `"status":"DOWN"` | `docker compose stop postgres` e `curl -i` no endpoint |
| CA-04 | Dado um PostgreSQL real iniciado pelo Testcontainers, quando o serviço inicia no teste, então a verificação de saúde responde 200 | Teste de integração executado por `./mvnw verify` |
| CA-05 | Dada uma classe de `domain` que importa Spring, quando a regra de arquitetura é avaliada, então ela acusa violação | Teste ArchUnit com classe de exemplo no código de teste |
| CA-06 | Dada uma classe de `application` que importa `adapter`, quando a regra de arquitetura é avaliada, então ela acusa violação | Teste ArchUnit com classe de exemplo no código de teste |
| CA-07 | Dado o container do serviço em execução, quando o usuário do processo é consultado, então o UID é diferente de 0 | `docker compose exec order-service id -u` |
| CA-08 | Dado o endpoint `/actuator/env`, quando é acessado, então responde 404 | Teste de integração |
| CA-09 | Dado o arquivo `.env` local, quando o Git verifica os arquivos ignorados, então `.env` aparece como ignorado | `git check-ignore .env` |
| CA-10 | Dado um push no GitHub, quando o workflow termina, então o resultado é sucesso e os testes foram executados | `gh run view --log` ou página Actions do repositório |
| CA-11 | Dado um teste que falha em uma branch temporária, quando o workflow roda, então o resultado é falha | Push na branch temporária e página Actions |
| CA-12 | Dada uma pessoa com os pré-requisitos instalados, quando ela segue apenas o README, então obtém 200 na verificação de saúde | Validação manual em um clone novo |
| CA-13 | Dado um push no GitHub, quando o workflow termina, então a imagem do `order-service` foi construída com sucesso | Etapa de imagem em `gh run view --log` |
| CA-14 | Dado um Dockerfile inválido em uma branch temporária, quando o workflow roda, então o resultado é falha | Push na branch temporária e página Actions |
| CA-15 | Dado um clone no Windows com `core.autocrlf=true`, quando os finais de linha do `mvnw` são consultados, então o arquivo de trabalho está em LF | `git ls-files --eol mvnw` mostra `w/lf` |
| CA-16 | Dado o `.env` sem alterações, quando o Compose é iniciado, então o PostgreSQL fica acessível na porta 5433 do computador | `docker compose port postgres 5432` termina em `:5433` |

## Decisões e premissas

- **Decisão/premissa:** Java 25, Spring Boot 4.2 e Maven.
  - **Motivo:** versões com suporte gratuito vigente; o Boot 3.5 deixou de ter esse suporte em junho de 2026.
  - **Impacto se mudar:** ajuste do `pom.xml`, do Dockerfile, do CI e de `.docs/DEVELOPMENT.md`.
- **Decisão/premissa:** um repositório com um módulo Maven por serviço.
  - **Motivo:** um único comando testa tudo, e o projeto fica fácil de visitar.
  - **Impacto se mudar:** cada serviço precisaria de build e CI próprios.
- **Decisão/premissa:** o Flyway entra com a primeira tabela, na spec seguinte.
  - **Motivo:** aqui ainda não há esquema para migrar.
  - **Impacto se mudar:** seria preciso criar uma migração sem utilidade.
- **Decisão/premissa:** o código é compilado para Java 25, e Docker e CI usam 25; no computador, JDK 25 é recomendado e 26 é aceito.
  - **Motivo:** o Spring Boot 4.2 suporta as duas versões, e o JDK 26 compila para Java 25.
  - **Impacto se mudar:** se a compilação com o JDK 26 falhar, será preciso instalar o JDK 25.
- **Decisão/premissa:** o PostgreSQL usa a porta 5433 no computador e 5432 entre containers.
  - **Motivo:** a 5432 costuma estar ocupada por outro PostgreSQL, como neste computador.
  - **Impacto se mudar:** ajuste no Compose, no `.env.example` e no README.
- **Decisão/premissa:** `compose.yaml` fica na raiz; `infra/` guardará arquivos de monitoramento e Terraform.
  - **Motivo:** `docker compose up` funciona logo após o clone.
  - **Impacto se mudar:** todos os comandos precisariam indicar o caminho do arquivo.
- **Decisão/premissa:** a porta padrão do serviço é 8080, alterável por variável de ambiente.
  - **Motivo:** é o padrão do Spring Boot.
  - **Impacto se mudar:** ajuste no Compose, no `.env.example` e no README.

## Pontos em aberto

Nenhum.

## Resultado esperado

Qualquer pessoa clona o repositório, segue o README e vê o `order-service` saudável, conectado ao PostgreSQL. Cada push é compilado e testado no GitHub, e a próxima spec pode tratar somente de pedidos.
