# Qualidade e testes

O objetivo é provar que o pedido termina corretamente mesmo quando algo falha.

## Tipos de teste

| Tipo | O que testa | Ferramentas | Docker |
| --- | --- | --- | --- |
| Domínio | Regras e transições de status | JUnit 5 | Não |
| Caso de uso | Sequência e chamadas às portas | JUnit 5, Mockito | Não |
| Arquitetura | Direção das dependências | ArchUnit | Não |
| Adapter | API, banco e Kafka | Spring Test, Testcontainers | Sim, exceto API isolada |
| Fluxo completo | Pedido pelos quatro serviços | Docker Compose | Sim |
| Carga | Latência e erros sob volume | k6 | Sim |

A maior parte dos testes fica em domínio e caso de uso, que rodam em milissegundos.

## Cenários obrigatórios

| Cenário | Resultado esperado | Etapa |
| --- | --- | --- |
| Pedido com dados inválidos | 400 e nada gravado | 1 |
| Mesma `Idempotency-Key` duas vezes | Um único pedido | 1 |
| Transição de status inválida | Rejeitada pelo domínio | 2 |
| Rollback ao criar o pedido | Nenhum evento publicado | 2 |
| Kafka fora do ar ao criar o pedido | Pedido aceito e evento publicado quando o Kafka volta | 2 |
| Mesmo evento entregue duas vezes | Efeito aplicado uma vez | 2 |
| 50 pedidos simultâneos para 1 unidade | 1 reserva e estoque em zero | 2 |
| Mensagem inválida | Vai para o dead-letter topic sem bloquear as próximas | 3 |
| Pagamento recusado | Pedido cancelado e estoque liberado | 3 |
| Pagamento sem resposta | Pedido cancelado após o tempo limite e estoque liberado | 3 |
| Pagamento aprovado após o cancelamento | Conforme a regra a definir na spec | 3 |
| Um pedido completo | Um único trace pelos quatro serviços | 4 |
| Requisição sem JWT | 401 | 5 |

## Como escrever

- O nome descreve o comportamento: `shouldCancelOrderWhenPaymentIsDeclined`.
- Um comportamento por teste, em três partes: preparar, executar e verificar.
- Cite o critério quando houver: `@DisplayName("CA-03: ...")`.
- Em fluxo assíncrono, use Awaitility em vez de `Thread.sleep`.
- Cada teste cria seus dados e não depende da ordem de execução.
- Use mock para as portas, nunca para objetos de domínio.

## Cobertura

Não há meta de porcentagem. O que conta é cada critério de aceite e cada cenário acima ter um teste que falharia sem a implementação.

## Falhas

- Um bug corrigido ganha primeiro um teste que o reproduz.
- Teste instável é tratado como bug: descubra a causa, não repita até passar.
- O CI roda todos os testes, exceto carga, e bloqueia o merge quando falha.
