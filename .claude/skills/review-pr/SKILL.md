---
name: review-pr
description: Revisa um PR ou as mudanças locais contra a spec e as regras deste projeto (hexagonal, Outbox, idempotência, saga, testes). Use quando o usuário pedir para revisar um PR ou conferir se a implementação atende à spec. Para bugs gerais, complementa o /code-review.
argument-hint: "[#PR ou NNN-nome da spec]"
---

# Revisar PR

Alvo: $ARGUMENTS (`#12` é um PR; `001` ou `001-nome` é uma spec; sem alvo, use as mudanças da branch atual e as ainda não commitadas)

Esta revisão só lê: não altere código, não comente no GitHub e não aprove o PR sem o usuário pedir.

## Passos

1. Obtenha o diff (`gh pr diff <n>` ou `git diff`) e leia os arquivos alterados por inteiro, não só as linhas do diff.
2. Encontre a spec em `.specs/`. Se não houver, avise e revise apenas as regras do projeto.
3. Confira cada item abaixo e confirme cada problema no código antes de relatar.

## O que conferir

**Spec**
- Cada critério de aceite tem implementação e um teste que falharia sem ela.
- Nada fora do escopo entrou e nada de "O que não fazer" foi violado.

**Arquitetura**
- `domain` não importa Spring, JPA ou Kafka; as dependências apontam para dentro.
- Entidades JPA e DTOs não vazam para o domínio; regra de negócio não está em controller, listener ou adapter.

**Mensageria**
- O evento é gravado no Outbox na mesma transação da mudança de estado.
- O consumidor grava o ID do evento processado na mesma transação do efeito.
- A chave é `orderId`; retry e dead-letter topic estão configurados; o trace é preservado.
- Mudança em evento existente continua compatível com os consumidores.

**Dados e concorrência**
- Migração Flyway já aplicada não foi editada.
- Transições de status inválidas são rejeitadas e a reserva de estoque resiste à concorrência.

**Segurança**
- Sem segredos no código; sem dados pessoais em logs ou eventos; entradas validadas.

## Entrega

1. Veredito: pode integrar ou precisa de mudanças.
2. Tabela de critérios: `CA-xx`, atendido ou não, teste correspondente.
3. Problemas, do mais ao menos grave, com `arquivo:linha`, cenário concreto de falha e correção sugerida.

Não relate preferências de estilo. Se não houver problemas, diga isso. Sugira `/code-review` para bugs gerais e `/security-review` quando a mudança tocar API, autenticação ou dados.
