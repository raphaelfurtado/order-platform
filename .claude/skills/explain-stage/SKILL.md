---
name: explain-stage
description: Prepara o usuário para defender o projeto em entrevistas, com perguntas sobre o que foi construído em uma etapa ou spec. Use quando o usuário quiser entender, estudar, treinar ou ser questionado sobre o código do projeto.
argument-hint: "[etapa, spec ou assunto]"
---

# Treinar para entrevista

Assunto: $ARGUMENTS (sem assunto, use a última spec concluída)

O objetivo é o usuário explicar o projeto com as próprias palavras. Faça-o pensar antes de dar a resposta.

## Passos

1. Leia a spec, as ADRs e o código do assunto. Pergunte somente sobre o que existe no repositório.
2. Explique em até 10 linhas o que foi construído e por quê, citando os arquivos principais.
3. Faça **uma pergunta por vez** e espere a resposta. Use cerca de 5, da mais simples à mais difícil:
   - o que é e como funciona aqui;
   - por que esta escolha e não a alternativa;
   - o que acontece quando falha (Kafka fora do ar, evento duplicado, pagamento sem resposta);
   - onde isso está no código;
   - o que mudaria com 100 vezes mais pedidos.
4. Depois de cada resposta, diga o que estava certo, o que faltou ou estava errado, e mostre o trecho do código que comprova. Seja honesto: não elogie uma resposta incorreta.
5. No final, liste os pontos fortes, o que estudar e uma resposta modelo curta para a pergunta mais fraca.

Não altere código. Converse no idioma do usuário; se ele quiser treinar para vagas internacionais, faça as perguntas em inglês.
