# Plano 002 - Criar e consultar pedidos

Spec: [002-criar-e-consultar-pedidos](../.specs/002-criar-e-consultar-pedidos.md)

## Passos

- [x] 1. Testes e esqueleto que compila, com os testes falhando
- [x] 2. Domínio: `Money`, `OrderItem`, `Order` (CA-01)
- [x] 3. Migrações, produtos de exemplo e persistência (CA-04, CA-12, CA-24, CA-31)
- [x] 4. Criação de pedido e idempotência (CA-01, CA-03, CA-08, CA-13 a CA-16, CA-25, CA-27, CA-33)
- [x] 5. API, validação e erros (CA-02, CA-05 a CA-11, CA-17 a CA-19, CA-22, CA-23, CA-28, CA-34)
- [x] 6. Listagem (CA-20, CA-21, CA-29, CA-32)
- [x] 7. Swagger (CA-26, CA-30)
- [x] 8. Compose, README, documentos e verificação completa

## Escolhas de implementação

- **Idempotência:** a chave é inserida com `ON CONFLICT DO NOTHING` na mesma transação do pedido. Uma solicitação simultânea com a mesma chave espera a primeira terminar. Se a primeira falhar, o rollback libera a chave.
- **Comparação de conteúdo:** feita com o próprio pedido gravado (cliente, produtos e quantidades), sem guardar um hash.
- **Produtos de exemplo:** migração repetível em `db/sample-data`, ativada por `spring.flyway.locations`.
- **Total:** gravado em `orders`, para a listagem não ler os itens.
- **Idioma:** mensagens de validação sempre em inglês, sem depender do idioma do servidor.

## Resultado dos critérios

Verificação em 2026-12-30: `./mvnw verify` com 77 testes, sem falhas (50 sem Docker e 27 com PostgreSQL real).

| ID | Verificação |
| --- | --- |
| CA-01 a CA-04 | `OrderApiIT`; total também em `OrderTest` |
| CA-05 a CA-07, CA-09 a CA-11 | `OrderControllerTest` |
| CA-08, CA-12 a CA-16 | `OrderApiIT`; regras também em `CreateOrderServiceTest` |
| CA-17 a CA-19 | `OrderControllerTest` |
| CA-20, CA-21 | `OrderApiIT` |
| CA-22, CA-23, CA-28 | `OrderControllerTest` |
| CA-24 | `DefaultMigrationsIT` |
| CA-25, CA-27, CA-29 a CA-33 | `OrderApiIT` |
| CA-26 | Exemplo executado sem alterações em `/swagger-ui.html`, com navegador automatizado e o ambiente do Compose |
| CA-34 | `OrderControllerTest` e `OrderApiIT` |

Os testes rápidos foram vistos falhando antes da implementação. Os de integração foram escritos junto com ela; em uma cópia com defeitos propositais em idempotência, ordenação e log, os sete testes relacionados falharam.

## Correções após a revisão

| Problema | Correção | Teste |
| --- | --- | --- |
| O serviço não iniciava com a configuração padrão em um banco que já tinha os produtos de exemplo | `spring.flyway.ignore-migration-patterns` | `DefaultMigrationsIT`; também repetido com o serviço real |
| O Swagger não mostrava a lista `errors` | Esquema `ApiProblem` | `OrderApiIT` (CA-30) |
| As regras de arquitetura passariam sem verificar nada se um pacote fosse renomeado | `allowEmptyShould` removido | `ArchitectureTest` |
| "Order created" era registrado antes do commit | Log depois da transação, com `TransactionOperations` | `CreateOrderServiceTest` |
| Fora do Docker, o serviço aceitava conexões de outras máquinas da rede (encontrado na revisão de segurança) | `server.address: 127.0.0.1`; a imagem Docker define `SERVER_ADDRESS=0.0.0.0` | `ActuatorEndpointsIT`; também conferido pelo IP da rede |
| Quantidade grande demais para um inteiro era informada como JSON inválido, sem o campo | `ApiExceptionHandler` trata `InputCoercionException` | `OrderControllerTest` (CA-06) |
| A resposta 500 não tinha teste (encontrado na revisão do PR) | Teste novo, sem mudança no código | `OrderControllerTest` |

Em uma cópia com os problemas de volta, os testes correspondentes falharam.
