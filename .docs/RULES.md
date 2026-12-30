# Regras

Regras obrigatórias do projeto. Uma exceção exige aprovação do usuário e uma ADR.

## Processo

- Não implemente funcionalidade sem spec em `pronta para implementação`.
- Faça apenas o que está na spec. Melhorias encontradas no caminho viram sugestão.
- Não faça commit, push ou deploy sem o usuário pedir.
- Não declare algo como concluído sem ter verificado. Diga o que não foi testado.

## Arquitetura

- As dependências apontam para dentro: `adapter` → `application` → `domain`.
- `domain` nunca importa Spring, JPA ou Kafka. Um teste ArchUnit garante isso.
- Um serviço nunca acessa o banco de outro.
- Não há biblioteca de domínio compartilhada: cada serviço tem sua cópia dos contratos.
- Não adicione CQRS completo, event sourcing, orquestrador de saga, Kubernetes, API gateway ou frontend.

## Mensageria

- Todo evento sai pelo Outbox, gravado na mesma transação da mudança de estado.
- Todo consumidor é idempotente e tem retry e dead-letter topic.
- A chave no Kafka é `orderId`.
- Mudança incompatível em um evento exige nova versão.

## Código

- Código, eventos, endpoints e `README.md` em inglês; os demais documentos, specs, planos e ADRs em português.
- `record` para DTOs, comandos, eventos e objetos de valor. Classe comum para `Order`, entidades JPA e serviços.
- Sem Lombok.
- Dinheiro em `BigDecimal`, nunca `double`. Instantes em `Instant` (UTC).
- Nunca edite uma migração Flyway já aplicada; crie outra.

## Testes

- Todo critério de aceite tem um teste ou uma verificação registrada.
- Testes de integração usam PostgreSQL e Kafka reais com Testcontainers, nunca H2.
- Não enfraqueça, ignore ou apague um teste para fazê-lo passar.

## Segurança

- Nenhum segredo no repositório: use variáveis de ambiente e um `.env.example` sem valores reais.
- Sem dados pessoais, tokens ou dados de pagamento em logs e eventos.
- Valide toda entrada da API. Erros não expõem stack trace nem SQL.
- A API exige JWT antes de qualquer publicação externa.
- Nunca use dados reais de cartão: o pagamento é simulado.
