---
name: implement-spec
description: Implementa uma spec aprovada de .specs/, com plano em .plans/, testes por critério de aceite e verificação final. Use quando o usuário pedir para implementar, executar ou continuar uma spec.
argument-hint: "[NNN ou NNN-nome]"
---

# Implementar spec

Spec: $ARGUMENTS (o número basta: `001` corresponde a `.specs/001-*.md`; sem argumento, liste as que estão em `pronta para implementação` ou `em implementação` e pergunte qual seguir)

## 1. Confira se pode começar

- `pronta para implementação`: siga.
- `em implementação`: leia o plano em `.plans/` e continue de onde parou.
- `rascunho`: pare e sugira `/review-spec NNN`. Não mude o status por conta própria.
- `concluída`: pare e pergunte o que o usuário deseja.
- A spec depende de outra que não está `concluída`: pare e avise qual.
- Há ponto em aberto `(bloqueante)`: pare e peça a decisão.

## 2. Planeje

Leia a spec inteira, `CLAUDE.md`, as ADRs relacionadas e o código afetado. Escreva `.plans/NNN-nome.md` (mesmo nome de arquivo da spec) com:

- link para a spec;
- passos pequenos em lista de tarefas (`- [ ]`), cada um deixando o projeto compilando e com testes passando;
- os critérios (`CA-xx`) atendidos por cada passo.

Mude o status da spec para `em implementação`. Mostre um resumo curto do plano e siga, a menos que ele revele uma decisão que a spec não cobre.

## 3. Implemente, passo a passo

1. Escreva o teste do comportamento e confirme que ele falha pelo motivo esperado.
2. Implemente o mínimo para passar, de dentro para fora: `domain`, `application`, `adapter`.
3. Rode os testes do módulo e marque o passo no plano.

Para evento Kafka novo ou alterado, siga também a skill `create-event`.

## 4. Limites

- Faça apenas o que está na spec. Melhorias encontradas no caminho viram sugestão no final.
- Se a spec estiver errada ou incompleta, pare e proponha a correção; não desvie em silêncio.
- Não enfraqueça, ignore ou apague um teste para fazê-lo passar.
- Não faça commit nem push, a menos que o usuário peça.

## 5. Verifique e conclua

1. Rode a verificação completa do projeto (`./mvnw verify` quando existir).
2. Execute o **Como verificar** de cada critério e registre o resultado no plano.
3. Só mude o status para `concluída` se todos os critérios foram verificados. Se algum não pôde ser (Docker desligado, por exemplo), mantenha `em implementação` e diga qual e por quê.

## Entrega

Informe o que foi feito, o resultado de cada critério, o que ficou pendente e as sugestões fora do escopo. Sugira `/review-pr`, depois `/security-review` quando a mudança tocar API, autenticação ou dados, e por fim `/commit-push`.
