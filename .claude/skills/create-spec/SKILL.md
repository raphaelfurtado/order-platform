---
name: create-spec
description: Cria uma ou várias specs numeradas em .specs/ (001-nome, 002-nome) a partir de uma ideia ou necessidade, seguindo o template do projeto. Aceita um intervalo, como 001-005, para criar várias de uma vez. Use quando o usuário pedir para criar, escrever ou especificar uma funcionalidade ou mudança, antes de qualquer código.
argument-hint: "[NNN ou NNN-NNN] [ideia ou tema]"
---

# Criar spec

Pedido: $ARGUMENTS

Uma boa spec permite que outra pessoa implemente e verifique a entrega sem perguntar nada. Esta skill só escreve a spec: não escreva código nem plano de execução.

## Numeração

Todo arquivo se chama `.specs/NNN-nome-em-kebab-case.md`, com três dígitos. O mesmo identificador vai no campo **Spec**, e o número, no título.

| Pedido | Resultado |
| --- | --- |
| `/create-spec <ideia>` | Uma spec, com o maior número existente + 1 |
| `/create-spec 003 <ideia>` | Uma spec, com o número 003 |
| `/create-spec 003-007 <tema>` | Cinco specs: 003, 004, 005, 006 e 007 |

- O intervalo inclui o primeiro e o último número. Aceite também `003 - 007` e `003 a 007`.
- Os números seguem a ordem de implementação: uma spec só depende de números menores.
- Nunca sobrescreva nem renumere uma spec existente. Se um número pedido já estiver em uso, avise qual e pergunte se deve usar os próximos livres.
- Se o intervalo estiver invertido ou não houver tema, pergunte antes de criar.

### Ao criar um intervalo

1. Divida o tema em entregas que funcionam e podem ser verificadas separadamente, uma por número.
2. Mostre a lista com número, nome e objetivo em uma linha, e peça a confirmação do usuário antes de escrever os arquivos.
3. Se o tema não render essa quantidade sem specs artificiais, ou exigir mais, diga isso e proponha a quantidade adequada.
4. Reúna as dúvidas de todas as specs em uma única rodada de perguntas.
5. Escreva cada spec completa, com a mesma qualidade de uma spec única. Cite as dependências em **Contexto** e deixe em **Fora do escopo** o que pertence a outra spec do intervalo, com o número dela.
6. No final, confira se não há sobreposição, lacuna ou dependência circular entre elas.

## Passos

1. **Entenda o ponto de partida.** Leia `CLAUDE.md`, as specs e ADRs relacionadas e o código afetado. Se já existir uma spec para o assunto, proponha atualizá-la em vez de duplicar.
2. **Avalie o tamanho.** Se a entrega tiver partes que funcionam e podem ser verificadas separadamente, proponha dividir em mais de uma spec, com números em sequência.
3. **Pergunte só o que muda a spec.** Faça de 1 a 4 perguntas, sobre regra de negócio, escopo ou comportamento em caso de falha. O que tiver um padrão razoável vira premissa registrada. O que o código responde, verifique no código.
4. **Escreva** em `.specs/NNN-nome-em-kebab-case.md`, com base em [template.md](template.md). Mantenha todas as seções, na mesma ordem e com os mesmos títulos. Troque todos os textos de orientação por conteúdo real. Use `Status: rascunho` e a data de hoje.
5. **Revise** com a lista abaixo e corrija antes de entregar.

## Lista de qualidade

- **Necessidade de negócio** descreve um problema e um valor observável, não uma tecnologia.
- **O que fazer** diz o resultado esperado, não a ordem de execução.
- **Fora do escopo** cita o que alguém poderia supor que está incluído.
- Cada item de **O que fazer** tem ao menos um critério de aceite, e nenhum critério cobre algo fora do escopo.
- Cada critério tem um único resultado observável, com valores concretos (status HTTP, estado do pedido, quantidade em estoque). Evite "funciona corretamente" e "é rápido".
- **Como verificar** cita um teste, comando ou passo manual específico.
- Há critérios para falhas, não só para o caminho feliz.
- Dúvidas reais estão em **Pontos em aberto**, com `(bloqueante)` quando impedem a implementação. Nunca invente uma resposta.

## Casos de falha a considerar

Inclua somente os que se aplicam:

- **API:** entrada inválida, recurso inexistente, requisição repetida, acesso sem permissão.
- **Eventos:** evento duplicado, fora de ordem, inválido ou que nunca chega; quem publica, quem consome e qual é a chave.
- **Saga:** o que é desfeito quando um passo falha ou expira.
- **Concorrência:** dois pedidos disputando o mesmo recurso.
- **Dados:** migração necessária e efeito em registros existentes.
- **Observabilidade:** como perceber que a funcionalidade falhou.

## Entrega

Informe o caminho de cada arquivo, as premissas mais importantes e os pontos em aberto. Sugira `/review-spec NNN`, começando pelo menor número. Não mude o status para `pronta para implementação`: essa decisão é do usuário.
