# Deploy

> Nada foi implantado ainda. Este documento descreve o plano e deve receber os comandos reais conforme cada parte for criada.

## Ambientes

| Ambiente | Como roda | Etapa |
| --- | --- | --- |
| Local | Docker Compose | 1 a 5 |
| CI | GitHub Actions com Testcontainers | 1 |
| AWS local | Terraform sobre um emulador | 5 |
| AWS real | Opcional, por um período curto, para validação | 5 |

## Imagens Docker

- Dockerfile em dois estágios: compilação com JDK e execução com JRE.
- O processo não roda como root.
- Versões de imagem fixas, sem `latest`.
- Health check pelo Actuator.

## CI

A cada atualização de um pull request e a cada push na `main`:

1. compilar e executar `./mvnw verify`;
2. construir as imagens;
3. na etapa 5, aplicar o Terraform no emulador e testar um pedido.

## AWS local

Terraform descreve RDS, ECS, Secrets Manager e rede. O Kafka continua no Docker Compose.

- **Primeira opção:** Floci. **Plano B:** MiniStack.
- Nenhum foi testado neste projeto. Comece a etapa 5 com uma prova pequena de RDS e ECS antes de escrever o restante.
- O emulador não reproduz por completo permissões, rede e balanceadores.
- No README, escreva "Terraform testado em emulador AWS local", e não "implantado na AWS".

## AWS real (opcional)

Exige aprovação do usuário a cada vez, porque gera custo.

Antes:

- [ ] alerta de orçamento no AWS Budgets (por exemplo, US$ 5);
- [ ] `terraform plan` revisado;
- [ ] JWT ativo e nenhuma porta de banco, Kafka ou Grafana aberta ao público;
- [ ] uma única instância RDS com quatro bancos, sem MSK nem EKS.

Depois:

- [ ] resultados da validação registrados;
- [ ] `terraform destroy`;
- [ ] conferir no console que nada ficou ativo.

## Configuração e segredos

- Configuração por variáveis de ambiente, sem valor sensível no repositório ou na imagem.
- Local: `.env`, ignorado pelo Git. CI: GitHub Secrets. AWS: Secrets Manager.
- O estado do Terraform pode conter segredos e nunca vai para o Git.

## Voltar atrás

- Aplicação: implantar novamente a imagem anterior.
- Banco: o Flyway não desfaz migrações. Corrija com uma nova e mantenha as mudanças compatíveis com a versão anterior do serviço.
