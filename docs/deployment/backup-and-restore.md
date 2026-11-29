# Backup e restauração

Meta (RNF07): backup diário, retenção de 30 dias. A infraestrutura definitiva está pendente (Q-INFRA); este é o procedimento mínimo.

## O que proteger

| Dado | Onde | Criticidade |
|---|---|---|
| Banco `nepher` | PostgreSQL da aplicação | Crítico (agenda, pedidos, financeiro) |
| Banco `keycloak` | PostgreSQL do Keycloak | Crítico (identidades) |
| Objetos | S3/R2 | Alto (fotos) |
| Configuração do realm | Export versionado | Médio |

## Procedimento com serviço gerenciado (recomendado)

- Backups automáticos diários com retenção de 30 dias e point-in-time recovery.
- Restauração testada **mensalmente** em ambiente isolado, com registro de tempo de recuperação.

## Procedimento manual (dev/staging)

```bash
docker compose exec nepher-postgres pg_dump -U postgres -Fc nepher   > nepher-$(date +%F).dump
docker compose exec nepher-postgres pg_dump -U postgres -Fc keycloak > keycloak-$(date +%F).dump

# restauração
docker compose exec -T nepher-postgres pg_restore -U postgres -d nepher --clean --if-exists < nepher-AAAA-MM-DD.dump
```

Backups contêm dados pessoais: armazenamento criptografado, acesso restrito e expurgo após a retenção.
