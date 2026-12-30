---
name: explain-stage
description: Explica o que foi construído em uma etapa ou spec, com as decisões, o comportamento em caso de falha e onde está no código. Use quando o usuário quiser entender, estudar ou revisar o próprio conhecimento sobre uma parte do projeto.
argument-hint: "[etapa, spec ou assunto]"
---

# Explicar etapa

Assunto: $ARGUMENTS (sem assunto, use a última spec concluída)

O objetivo é que o usuário consiga manter e evoluir essa parte do sistema com segurança.

## Passos

1. Leia a spec, as ADRs e o código do assunto. Explique somente o que existe no repositório.
2. Resuma em até 10 linhas o que foi construído e por quê, citando os arquivos principais.
3. Explique:
   - o caminho principal, do início ao fim, com `arquivo:linha`;
   - por que esta escolha e não a alternativa;
   - o que acontece quando falha (Kafka fora do ar, evento duplicado, pagamento sem resposta);
   - o que tomar cuidado ao alterar.
4. Ofereça verificar o entendimento. Se o usuário aceitar, faça **uma pergunta por vez**, espere a resposta e corrija com honestidade, mostrando o trecho do código que comprova.

Não altere código. Converse no idioma do usuário.
