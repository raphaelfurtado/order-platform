# Guia para agentes

Ponto de entrada para qualquer agente de IA que trabalhe neste repositório. As regras obrigatórias estão em [RULES.md](RULES.md).

## O projeto

Sistema de pedidos de loja virtual com quatro microsserviços Java que conversam por Kafka: `order-service`, `inventory-service`, `payment-service` e `notification-service`. Clareza e facilidade de manutenção valem mais que quantidade de recursos.

**Estado atual:** o `order-service` cria, consulta e lista pedidos e publica `OrderCreated` no Kafka (specs 001 a 003). Ainda não há consumidores nem os outros serviços. Veja o status de cada entrega em `.specs/`.

## O que ler

Leia apenas o que a tarefa exige:

| Tarefa | Documento |
| --- | --- |
| Entender o problema, o fluxo do pedido e os termos | [BUSINESS.md](BUSINESS.md) |
| Criar ou mover classes, pacotes ou serviços | [ARCHITECTURE.md](ARCHITECTURE.md) |
| Mexer em status, eventos, Outbox ou saga | [DESIGN.md](DESIGN.md) e [events.md](events.md) |
| Criar endpoint, resposta de erro, log, métrica ou painel | [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) |
| Preparar o ambiente, compilar ou fazer commit | [DEVELOPMENT.md](DEVELOPMENT.md) |
| Escrever ou revisar testes | [QA.md](QA.md) |
| Containers, CI, Terraform ou AWS | [DEPLOY.md](DEPLOY.md) |

## Onde fica cada coisa

- `.docs/`: como o projeto é e como trabalhar nele.
- `.specs/`: o que fazer e por quê, uma spec por entrega, em `NNN-nome.md`. O número indica a ordem de implementação.
- `.plans/`: como executar cada spec, com o mesmo nome de arquivo.
- `.adrs/`: decisões técnicas e alternativas.
- `.claude/skills/`: processos executáveis.

## Fluxo de trabalho

`/create-spec` → `/review-spec` → aprovação do usuário → `/implement-spec` → `/review-pr` → `/security-review` → `/commit-push`

Status da spec: `rascunho` → `pronta para implementação` → `em implementação` → `concluída`. Só o usuário aprova a passagem para `pronta para implementação`.

Para revisar um PR já aberto no GitHub e publicar o resultado nele: `/code-reviewr <link-do-PR>`.

Skills de apoio: `/create-event` para eventos Kafka, `/create-adr` para decisões técnicas e `/explain-stage` para entender uma parte do sistema.

## Em caso de conflito

1. O pedido atual do usuário.
2. `RULES.md`.
3. A spec aprovada.
4. ADRs aceitas.
5. Os demais documentos.

Se o código e um documento divergirem, avise o usuário e proponha qual dos dois corrigir. Quando uma entrega mudar algo descrito aqui, atualize o documento na mesma entrega.
