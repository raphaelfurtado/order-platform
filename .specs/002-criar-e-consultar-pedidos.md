# 002 - Criar e consultar pedidos

- **Spec:** `002-criar-e-consultar-pedidos`
- **Status:** concluída
- **Data:** 2026-12-29

## Contexto

Depende da spec `001-fundacao-order-service`, já concluída, que entregou o serviço conectado ao PostgreSQL, ainda sem tabelas nem endpoints de negócio. Esta é a primeira funcionalidade do sistema.

As regras de negócio estão em `.docs/BUSINESS.md` (RN-01, RN-02, RN-07 e RN-08), os status em `.docs/DESIGN.md` e os padrões da API em `.docs/DESIGN_SYSTEM.md`.

Nesta etapa ainda não há Kafka, estoque nem pagamento. Por isso, todo pedido permanece em `CREATED`.

## Necessidade de negócio

O cliente da loja precisa registrar um pedido e consultar depois o que comprou, quanto custou e em que situação está. A loja precisa ter certeza de que o preço é o definido por ela e de que uma tentativa repetida não gera um segundo pedido.

Reserva de estoque, pagamento e notificação dependem de um pedido registrado. Sem esta entrega, nenhuma etapa seguinte pode começar.

## Escopo

### Dentro do escopo

- `POST /api/v1/orders`: criar pedido.
- `GET /api/v1/orders/{orderId}`: consultar um pedido.
- `GET /api/v1/orders?customerId={id}&page={n}&size={n}`: listar os pedidos de um cliente.
- Tabela de produtos, usada para obter o preço, com produtos de exemplo somente no Docker Compose e nos testes.
- Proteção contra envio repetido com `Idempotency-Key`.
- Erros padronizados e documentação no Swagger.

### Fora do escopo

- Publicação de eventos, Outbox e Kafka (etapa 2).
- Verificação ou reserva de estoque (etapa 2).
- Pagamento, notificação e cancelamento de pedido (etapa 3).
- Alteração ou exclusão de pedido.
- API para consultar ou cadastrar produtos.
- Cadastro ou validação da existência do cliente.
- Autenticação (etapa 5).
- Métricas, tracing, logs em JSON e `traceId` nas respostas de erro (etapa 4).

## O que fazer

- Criar pedido com `customerId` e uma lista de itens contendo `productId` e `quantity`.
- Obter nome e preço de cada produto da tabela de produtos e guardá-los no pedido, para que mudanças futuras de preço não alterem pedidos existentes.
- Calcular o total do pedido no servidor.
- Responder à criação com status 201, header `Location` e o pedido completo: `id`, `customerId`, `status`, `items` (`productId`, `productName`, `unitPrice`, `quantity`, `subtotal`), `total` e `createdAt`.
- Consultar um pedido pelo ID, com o mesmo formato da criação.
- Listar os pedidos de um cliente, do mais recente para o mais antigo, com `content`, `page`, `size`, `totalElements` e `totalPages`. Cada pedido da lista traz somente `id`, `status`, `total` e `createdAt`.
- Aceitar o header opcional `Idempotency-Key`, de 1 a 100 caracteres e não vazio, e devolver o pedido original quando a mesma solicitação for repetida.
- Rejeitar dados inválidos informando cada campo com problema, no formato Problem Details.
- Não consumir a `Idempotency-Key` de uma solicitação rejeitada, para que ela possa ser corrigida e reenviada com a mesma chave.
- Criar as tabelas por migração do Flyway.
- Carregar os produtos de exemplo por migrações em uma pasta separada, desativada por padrão e ativada por configuração no Docker Compose e nos testes.
- Registrar em log `INFO` a criação de cada pedido, com o `orderId`.
- Documentar os três endpoints no Swagger, com exemplos que usem produtos existentes.

## O que não fazer

- Não aceitar preço, total, nome do produto ou status enviados pelo cliente; se vierem, não têm efeito.
- Não criar a tabela de Outbox, eventos ou qualquer código de Kafka.
- Não implementar mudanças de status além da criação em `CREATED`.
- Não devolver entidades JPA na API nem colocar anotações de JPA em `domain`.
- Não registrar `customerId` nem o corpo da requisição em log.
- Não criar cache nem filtros adicionais na listagem.

## Critérios de aceite

| ID    | Critério verificável | Como verificar |
| ----- | -------------------- | -------------- |
| CA-01 | Dados dois produtos de R$ 10,50 e R$ 20,00, quando um pedido com 2 unidades do primeiro e 1 do segundo é criado, então a resposta é 201 com `status` `CREATED` e `total.amount` `"41.00"` | Teste de integração da API com PostgreSQL |
| CA-02 | Dado um pedido criado, quando o endereço do header `Location` é consultado, então a resposta é 200 com o mesmo conteúdo da criação | Teste de integração da API |
| CA-03 | Dada uma requisição com campos extras `unitPrice` e `total` de valor 0.01, quando o pedido é criado, então o total usa o preço da tabela de produtos | Teste de integração da API |
| CA-04 | Dado um pedido criado, quando o preço do produto muda na tabela, então a consulta do pedido mantém o preço e o total originais | Teste de integração com PostgreSQL |
| CA-05 | Dada uma lista de itens vazia, quando o pedido é enviado, então a resposta é 400 com erro no campo `items` | Teste da API |
| CA-06 | Dada uma quantidade igual a 0 ou a 101, quando o pedido é enviado, então a resposta é 400 com erro no campo `items[0].quantity` | Teste parametrizado da API |
| CA-07 | Dado um pedido com 51 itens, quando é enviado, então a resposta é 400 com erro no campo `items` | Teste da API |
| CA-08 | Dado um `productId` inexistente, quando o pedido é enviado, então a resposta é 400 com erro no campo `items[0].productId` | Teste de integração da API |
| CA-09 | Dado o mesmo `productId` em dois itens, quando o pedido é enviado, então a resposta é 400 com erro no campo `items` | Teste da API |
| CA-10 | Dado um pedido sem `customerId`, quando é enviado, então a resposta é 400 com erro no campo `customerId` | Teste da API |
| CA-11 | Dado um JSON malformado, quando é enviado, então a resposta é 400 em `application/problem+json`, sem nome de classe nem stack trace | Teste da API |
| CA-12 | Dado um pedido rejeitado por produto inexistente no segundo item, quando o banco é consultado, então não há pedido nem item gravado | Teste de integração com PostgreSQL |
| CA-13 | Dada uma `Idempotency-Key` já usada, quando a mesma solicitação é repetida, então a resposta é 201 com o mesmo `id` e existe um único pedido no banco | Teste de integração com PostgreSQL |
| CA-14 | Dada uma `Idempotency-Key` já usada, quando é enviada com outro conteúdo, então a resposta é 409 e nenhum pedido é criado | Teste de integração com PostgreSQL |
| CA-15 | Dadas 10 solicitações simultâneas iguais com a mesma `Idempotency-Key`, quando todas terminam, então todas respondem 201 com o mesmo `id` e existe um único pedido no banco | Teste de concorrência com PostgreSQL |
| CA-16 | Dadas duas solicitações iguais sem `Idempotency-Key`, quando são enviadas, então dois pedidos são criados | Teste de integração da API |
| CA-17 | Dada uma `Idempotency-Key` com 101 caracteres, vazia ou só com espaços, quando é enviada, então a resposta é 400 | Teste parametrizado da API |
| CA-18 | Dado um `orderId` inexistente, quando é consultado, então a resposta é 404 em `application/problem+json` | Teste da API |
| CA-19 | Dado um `orderId` que não é UUID, quando é consultado, então a resposta é 400 | Teste da API |
| CA-20 | Dados 3 pedidos do cliente A e 1 do cliente B, quando A é listado com `size=2`, então a página 0 traz os 2 pedidos mais recentes de A e informa `totalElements` 3 e `totalPages` 2 | Teste de integração com PostgreSQL |
| CA-21 | Dado um cliente sem pedidos, quando é listado, então a resposta é 200 com `content` vazio e `totalElements` 0 | Teste de integração da API |
| CA-22 | Dada uma listagem sem `customerId` ou com um valor que não é UUID, quando é solicitada, então a resposta é 400 | Teste parametrizado da API |
| CA-23 | Dado `size=101` ou `page=-1`, quando a listagem é solicitada, então a resposta é 400 | Teste parametrizado da API |
| CA-24 | Dado um banco vazio e a configuração padrão, quando o serviço inicia, então as tabelas existem e a tabela de produtos está vazia | Teste de integração com PostgreSQL |
| CA-25 | Dado um pedido criado, quando os logs são lidos, então há uma linha `INFO` com o `orderId` e sem o `customerId` | Teste com captura de log |
| CA-26 | Dado o ambiente iniciado pelo Compose, quando o exemplo do Swagger é executado sem alterações, então a resposta é 201 | Validação manual em `/swagger-ui.html` |
| CA-27 | Dada uma `Idempotency-Key` já usada, quando a mesma solicitação é repetida com os itens em outra ordem, então a resposta é 201 com o mesmo `id` | Teste de integração com PostgreSQL |
| CA-28 | Dado um pedido sem `customerId` e com quantidade 0, quando é enviado, então a resposta é 400 com erros nos campos `customerId` e `items[0].quantity` | Teste da API |
| CA-29 | Dada uma listagem sem `page` e `size`, quando um cliente com 21 pedidos é consultado, então a resposta traz os 20 mais recentes | Teste de integração com PostgreSQL |
| CA-30 | Dado o documento OpenAPI, quando é consultado, então os três endpoints têm resumo e respostas de erro documentadas | Teste em `/v3/api-docs` |
| CA-31 | Dado um banco vazio e os dados de exemplo ativados, quando o serviço inicia, então existem ao menos 5 produtos | Teste de integração com PostgreSQL |
| CA-32 | Dada uma listagem com pedidos, quando a resposta é lida, então cada pedido tem exatamente os campos `id`, `status`, `total` e `createdAt` | Teste de integração da API |
| CA-33 | Dada uma solicitação rejeitada com 400, quando é corrigida e reenviada com a mesma `Idempotency-Key`, então a resposta é 201 | Teste de integração com PostgreSQL |
| CA-34 | Dada uma quantidade igual a 1.5, quando o pedido é enviado, então a resposta é 400 e nenhum pedido é criado | Teste de integração da API |

## Decisões e premissas

- **Decisão/premissa:** o preço vem de uma tabela de produtos do `order-service`, escolha confirmada pelo usuário.
  - **Motivo:** o cliente da API não pode definir quanto paga.
  - **Impacto se mudar:** altera o contrato de criação e os critérios CA-01, CA-03, CA-04 e CA-08.
- **Decisão/premissa:** o `inventory-service` terá sua própria lista de produtos para estoque, com os mesmos IDs.
  - **Motivo:** cada serviço tem seu banco.
  - **Impacto se mudar:** seria preciso definir um serviço dono dos produtos.
- **Decisão/premissa:** o cliente não pode cancelar pedidos nesta etapa.
  - **Motivo:** o cancelamento depende da devolução de estoque, que chega com a saga na etapa 3.
  - **Impacto se mudar:** novo endpoint e novas transições de status.
- **Decisão/premissa:** a mesma solicitação é a que tem `customerId`, produtos e quantidades iguais; a ordem dos itens não importa.
  - **Motivo:** são os dados que definem o pedido.
  - **Impacto se mudar:** altera quando a API responde 409.
- **Decisão/premissa:** a repetição responde 201, como a original, e as chaves não expiram.
  - **Motivo:** quem repete por falha de rede recebe a resposta que perdeu, e o volume é pequeno.
  - **Impacto se mudar:** ajuste de CA-13 e CA-15, ou uma rotina de limpeza.
- **Decisão/premissa:** limites de 50 itens por pedido, 100 unidades por item, página padrão de 20 e máxima de 100, confirmados pelo usuário.
  - **Motivo:** evitam requisições abusivas e são suficientes para o uso previsto.
  - **Impacto se mudar:** ajuste das validações e de CA-06, CA-07 e CA-23.
- **Decisão/premissa:** a listagem traz um resumo de cada pedido, sem os itens.
  - **Motivo:** a resposta fica pequena, e os itens estão disponíveis na consulta por ID.
  - **Impacto se mudar:** altera o contrato da listagem e CA-32.
- **Decisão/premissa:** os produtos de exemplo ficam fora das migrações principais.
  - **Motivo:** um banco de produção não deve receber produtos fictícios.
  - **Impacto se mudar:** ajuste de CA-24 e CA-31.
- **Decisão/premissa:** um produto repetido em dois itens é rejeitado, em vez de ter as quantidades somadas.
  - **Motivo:** a repetição costuma ser erro de quem envia, e somar poderia ultrapassar o limite sem aviso.
  - **Impacto se mudar:** ajuste de CA-09 e da comparação de solicitações iguais.
- **Decisão/premissa:** pedidos com o mesmo `createdAt` são ordenados pelo `id`, e `createdAt` tem precisão de microssegundos.
  - **Motivo:** a paginação não repete nem omite pedidos, e o valor da criação é igual ao lido do PostgreSQL.
  - **Impacto se mudar:** CA-02 e CA-20 poderiam falhar de forma intermitente.
- **Decisão/premissa:** todos os valores são em `BRL`, com duas casas decimais.
  - **Motivo:** a loja opera em uma única moeda.
  - **Impacto se mudar:** seria preciso definir conversão e pedidos com moedas mistas.
- **Decisão/premissa:** sem autenticação, qualquer pessoa com acesso à API consulta pedidos de qualquer cliente.
  - **Motivo:** o serviço roda somente em ambiente local até a etapa 5.
  - **Impacto se mudar:** publicar antes disso exige antecipar o JWT.

## Pontos em aberto

Nenhum.

## Resultado esperado

Pelo Swagger, uma pessoa cria um pedido com produtos de exemplo, recebe o total calculado pelo sistema, consulta o pedido pelo ID e vê a lista de pedidos do cliente. Repetir o envio com a mesma chave não cria outro pedido, e dados inválidos recebem uma resposta que indica o que corrigir.
