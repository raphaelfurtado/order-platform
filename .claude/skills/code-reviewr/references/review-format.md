# Formato da revisão

O agente grava `<RUN_DIR>/review.json`. O script `review.mjs` valida o arquivo, monta os comentários e calcula o veredito.

```json
{
  "summary": "2 a 4 frases: o que o PR faz, a qualidade geral e o que mais importa resolver.",
  "coverage": {
    "patterns": "As dependências apontam para dentro, e o domínio não usa Spring.",
    "performance": "…",
    "functionality": "…",
    "readability": "…",
    "a11y": "Não se aplica: o projeto não tem frontend.",
    "i18n": "…",
    "qa": "…",
    "o11y": "…",
    "security": "…"
  },
  "comments": [
    {
      "path": "order-service/src/main/java/io/github/raphaelfurtado/orderplatform/order/application/service/CreateOrderService.java",
      "line": 42,
      "startLine": 38,
      "side": "RIGHT",
      "label": "issue",
      "blocking": true,
      "area": "functionality",
      "subject": "A chave continua ocupada quando o pedido é rejeitado",
      "discussion": "Com um produto inexistente, … Isso faz … Sugestão: …"
    }
  ],
  "generalFindings": []
}
```

- **`coverage`**: as oito primeiras áreas são obrigatórias. Diga o que foi verificado e o resultado, ou por que não se aplica. As extras são opcionais: `security`, `data`, `api`, `docs`, `deps`, `infra`.
- **`comments`**: `line` precisa estar no diff. `RIGHT` (padrão) usa a numeração do arquivo novo; `LEFT`, a do antigo, para linhas removidas. `startLine` é opcional e fica no mesmo trecho do diff.
- **`generalFindings`**: mesmos campos, sem posição. Para o que não tem linha no diff: teste que faltou, arquivo que deveria ter mudado, problema de desenho. Cite o arquivo no texto. Conta para o veredito.
- **`blocking`** e **`area`** viram as decorações: `**issue (blocking, functionality):** …`. Não escreva o rótulo no `subject`.

## Rótulos (Conventional Comments)

| Rótulo       | Quando usar                                                      | Bloqueia?         |
| ------------ | ---------------------------------------------------------------- | ----------------- |
| `issue`      | Problema concreto que precisa ser resolvido antes do merge       | Sempre            |
| `todo`       | Mudança pequena e necessária                                     | Se `blocking`     |
| `chore`      | Tarefa de processo exigida antes do merge (ex.: gerar migração)  | Se `blocking`     |
| `question`   | Dúvida real, cuja resposta pode mudar a avaliação                | Se `blocking`     |
| `suggestion` | Melhoria com ganho claro                                         | Se `blocking`     |
| `nitpick`    | Preferência trivial                                              | Nunca             |
| `thought`    | Ideia para o futuro                                              | Nunca             |
| `note`       | Informação que o autor deve saber                                | Nunca             |
| `praise`     | Algo bem feito, específico e sincero                             | Nunca             |

## Veredito

Um `issue` ou qualquer comentário `blocking` resulta em **request changes**. Sem nenhum, **approve**. Não existe revisão neutra. Quem calcula é o script.
