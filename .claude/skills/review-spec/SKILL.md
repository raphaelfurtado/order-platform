---
name: review-spec
description: Analisa e melhora uma spec de .specs/, procurando lacunas, contradições e critérios não verificáveis antes da implementação. Use quando o usuário pedir para revisar, analisar, melhorar ou aprovar uma spec.
argument-hint: "[NNN ou NNN-nome]"
---

# Revisar spec

Spec: $ARGUMENTS (o número basta: `001` corresponde a `.specs/001-*.md`; sem argumento, liste as que estão em `rascunho` e pergunte qual revisar)

Leia a spec como quem vai implementá-la sem poder fazer perguntas. Não escreva código.

## O que verificar

1. **Estrutura:** todas as seções de [template.md](../create-spec/template.md) presentes, na ordem, sem texto de orientação sobrando.
2. **Fatos:** arquivos, módulos, endpoints e eventos citados existem e se comportam como descrito. Confira no código.
3. **Coerência:** escopo, O que fazer, O que não fazer e critérios não se contradizem, nem contradizem `CLAUDE.md`, as ADRs ou outras specs.
4. **Cobertura:** cada item de O que fazer tem critério de aceite, incluindo os casos de falha relevantes (duplicidade, ordem, tempo esgotado, concorrência, entrada inválida, permissão).
5. **Verificabilidade:** cada critério tem um resultado concreto e uma forma específica de verificar.
6. **Tamanho:** nada além do necessário para o objetivo; se for grande demais, proponha a divisão.
7. **Premissas:** alguma premissa é, na verdade, uma decisão que o usuário precisa tomar?

## Como agir

- **Corrija direto** o que não muda o significado: clareza, estrutura, critério vago cujo valor já está na spec.
- **Pergunte antes** de mudar escopo, regra de negócio ou decisão. Traga uma recomendação.
- Não crie problemas para preencher a revisão. Se a spec está boa, diga isso.
- Se a spec estiver `em implementação` ou `concluída`, não a altere sem confirmação.

## Entrega

1. Veredito: pronta ou não pronta.
2. Problemas que bloqueiam a implementação, do mais ao menos grave.
3. O que foi corrigido.
4. Decisões que dependem do usuário.

Se não houver ponto bloqueante, pergunte se o usuário aprova. Só mude o status para `pronta para implementação` depois de um sim explícito.
