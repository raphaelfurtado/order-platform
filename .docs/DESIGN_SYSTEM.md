# Design system

O projeto não tem interface web. O que o usuário vê são a API, os logs e os painéis do Grafana, e este documento padroniza os três. Se um frontend entrar no escopo, cores, tipografia e componentes serão definidos aqui.

## API REST

- Recursos no plural e em inglês: `/api/v1/orders`.
- JSON em `camelCase`; enums em `UPPER_SNAKE_CASE`.
- IDs em UUID; datas em ISO 8601, UTC.
- Valor monetário como objeto, com o número em texto para não perder precisão: `{"amount": "149.90", "currency": "BRL"}`.
- Listas sempre paginadas, com `page` (a partir de 0) e `size` na requisição, e `content`, `page`, `size`, `totalElements` e `totalPages` na resposta.

| Situação | Status |
| --- | --- |
| Consulta com sucesso | 200 |
| Pedido criado, com header `Location` | 201 |
| JSON malformado ou campo inválido | 400 |
| Sem autenticação | 401 |
| Sem permissão | 403 |
| Recurso inexistente | 404 |
| Conflito de estado, ou `Idempotency-Key` repetida com outro conteúdo | 409 |
| Erro inesperado | 500 |

`POST /api/v1/orders` aceita o header `Idempotency-Key`. A mesma chave com o mesmo conteúdo devolve o pedido original.

### Erros

Formato Problem Details (RFC 9457), suportado pelo Spring:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "The request has invalid fields",
  "errors": [{"field": "items", "message": "must not be empty"}],
  "traceId": "4bf92f3577b34da6a3ce929d0e0e4736"
}
```

`errors` e `traceId` são extensões do projeto; `traceId` entra com o tracing, na etapa 4. A mensagem diz o que corrigir e nunca expõe classe, SQL ou stack trace.

### Swagger

Todo endpoint tem resumo, exemplo de requisição e respostas de erro documentadas.

## Logs

- JSON, uma linha por evento, mensagem em inglês.
- Campos fixos: `timestamp`, `level`, `service`, `traceId`, `spanId`, `message` e, quando existir, `orderId`.

| Nível | Quando usar |
| --- | --- |
| `ERROR` | Alguém precisa agir |
| `WARN` | Algo falhou, mas o sistema se recuperou (retry) |
| `INFO` | Mudança relevante de negócio (pedido confirmado) |
| `DEBUG` | Detalhe para desenvolvimento |

## Métricas

- Nomes no padrão do Micrometer, com pontos: `orders.created`, `orders.cancelled`.
- Tags com poucos valores possíveis: `status`, `reason`. Nunca `orderId` ou `customerId`, que criariam uma série por pedido.

## Painéis do Grafana

- Um painel geral: pedidos por status, latência, erros e dead-letter topic, nessa ordem.
- O título diz o que é medido e a unidade: "Latência da API, p95 (ms)".
- Verde para confirmado, vermelho para erro, amarelo para atenção e cinza para cancelado por regra de negócio. A cor nunca é a única informação.
- Painéis versionados como código em `infra/`.
