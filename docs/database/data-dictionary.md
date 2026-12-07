# Dicionário de dados

Só tabelas **criadas por migração**. Tabelas planejadas estão em `entity-relationship.md`.

## `usuarios` (V1)

Identidade de negócio global. Uma linha por identidade do Keycloak. Não guarda credenciais.

| Coluna | Tipo | Nulo | Padrão | Descrição |
|---|---|---|---|---|
| `id` | `uuid` | não | `gen_random_uuid()` | Identificador interno |
| `identity_issuer` | `varchar(255)` | não | — | Claim `iss` do token (URL do realm) |
| `identity_subject` | `varchar(255)` | não | — | Claim `sub` (ID do usuário no Keycloak) |
| `nome` | `varchar(150)` | não | — | Nome de exibição; inicializado com `name` ou `preferred_username` do token |
| `email` | `varchar(254)` | sim | — | Cópia do claim `email`. Não é chave de vínculo |
| `email_verificado` | `boolean` | não | `false` | Cópia de `email_verified` |
| `telefone` | `varchar(16)` | sim | — | E.164 (`+5598...`) |
| `telefone_verificado_em` | `timestamptz` | sim | — | Preenchido pela verificação de OTP (RF02); zerado quando o telefone muda |
| `foto_url` | `text` | sim | — | Referência ao objeto no storage (Fase 4) |
| `ativo` | `boolean` | não | `true` | Falso bloqueia o acesso à API mesmo com token válido |
| `desativado_em` | `timestamptz` | sim | — | Momento da desativação |
| `criado_em` | `timestamptz` | não | `now()` | — |
| `atualizado_em` | `timestamptz` | não | `now()` | — |
| `versao` | `bigint` | não | `0` | Lock otimista (`@Version`) |

Dados pessoais: `nome`, `email`, `telefone`, `foto_url`. Base legal e retenção a validar (RNF04, Q-RETENCAO).

## Tabelas da V2 (Fase 3)

### `prestadores`
Tenant. `tipo` AUTONOMO|ESTABELECIMENTO; `cpf_cnpj` normalizado sem pontuação (maiúsculas no CNPJ alfanumérico); `fuso_horario` IANA (padrão `America/Fortaleza`); `status` PENDENTE_APROVACAO → (COMPLEMENTACAO_SOLICITADA ↔) APROVADO ↔ SUSPENSO, BLOQUEADO; `status_motivo` é a última justificativa, exibida ao prestador; histórico completo na auditoria. Dados pessoais: `cpf_cnpj` (quando CPF), `telefone_contato`, `email_contato`. CPF/CNPJ só é devolvido pela API a administradores.

### `categorias`
Global. `slug` derivado do nome (sem acentos), imutável.

### `membros_equipe`, `membro_papeis`, `membro_permissoes`
Vínculo pessoa × prestador, papéis (`ADMIN`, `PROFISSIONAL`) e permissões granulares (permissions-matrix v3). Desligar = `status = DESATIVADO` + `desativado_em`; sem exclusão física. Um novo convite aceito reativa o vínculo com papéis e permissões padrão.

### `convites_equipe`
`token_hash` = SHA-256 do token (256 bits aleatórios, Base64 URL). `email` opcional restringe o aceite à conta com o mesmo e-mail verificado. Expiração derivada de `expira_em` (padrão 7 dias, `nepher.tenant.invitation-ttl`).

### `registros_auditoria`
`operacao` (ex.: `TENANT_STATUS_CHANGED`, `MEMBER_PERMISSIONS_CHANGED`, `INVITATION_ACCEPTED`, `CROSS_MEMBER_ACCESS_DENIED`), `detalhes` JSONB mínimo (estado antes/depois), `motivo`, `correlation_id`. Sem FKs, para sobreviver a anonimização.
