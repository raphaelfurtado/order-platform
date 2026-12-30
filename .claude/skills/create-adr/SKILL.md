---
name: create-adr
description: Registra uma decisão técnica em .adrs/, com contexto, alternativas e consequências. Use quando o usuário tomar ou pedir para documentar uma decisão de arquitetura, tecnologia ou padrão com alternativas reais.
argument-hint: "[decisão]"
---

# Criar ADR

Decisão: $ARGUMENTS

Registre apenas decisões difíceis de reverter ou que alguém questionaria depois. Detalhes de uma única entrega ficam em "Decisões e premissas" da spec.

## Passos

1. Leia as ADRs existentes. Se a nova decisão contrariar uma delas, crie outra e marque a antiga como `substituída por ADR-NNN`; não reescreva o histórico.
2. Se o motivo ou as alternativas não estiverem claros na conversa ou no código, pergunte. Não invente justificativa.
3. Escreva `.adrs/NNN-titulo-em-kebab-case.md`, com o próximo número livre:

```markdown
# ADR-NNN: <decisão em uma frase>

- **Status:** proposta | aceita | substituída por ADR-NNN
- **Data:** YYYY-MM-DD

## Contexto

Problema e restrições que exigiram a decisão.

## Decisão

O que foi decidido, em voz ativa.

## Alternativas consideradas

- **<Alternativa>:** por que não foi escolhida.

## Consequências

- **Ganhos:** ...
- **Custos:** ... (toda decisão tem algum)
- **Rever se:** condição concreta que mudaria a decisão.
```

4. Use `aceita` somente se o usuário já decidiu; caso contrário, `proposta`.

Mantenha em até uma página: o texto deve servir para o README e para explicar a decisão em uma entrevista.
