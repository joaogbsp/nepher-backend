# Diagrama entidade-relacionamento

Implementado até agora: **`usuarios`**. O restante é o modelo-alvo do I1 (núcleo operacional) e será criado por migrações nas fases 3 a 5. O modelo do I2 (comercial) está descrito em `model-evolution.md` e ganha diagrama próprio quando for detalhado.

```mermaid
erDiagram
    usuarios {
        uuid id PK
        varchar identity_issuer
        varchar identity_subject
        varchar nome
        varchar email
        boolean email_verificado
        varchar telefone
        timestamptz telefone_verificado_em
        boolean ativo
        timestamptz criado_em
        bigint versao
    }
    prestadores {
        uuid id PK
        varchar nome_fantasia
        varchar razao_social
        varchar cpf_cnpj
        uuid categoria_id FK
        varchar status
        varchar fuso_horario
        varchar conta_gateway_id
    }
    categorias {
        uuid id PK
        varchar slug
        varchar nome
    }
    enderecos {
        uuid id PK
        uuid prestador_id FK
        uuid cliente_id FK
        varchar cep
        varchar cidade
        varchar bairro
        geography localizacao
    }
    membros_equipe {
        uuid id PK
        uuid tenant_id FK
        uuid usuario_id FK
        varchar status
    }
    membro_papeis {
        uuid membro_id FK
        varchar papel
    }
    membro_permissoes {
        uuid tenant_id FK
        uuid membro_id FK
        varchar permissao
        uuid concedida_por FK
        timestamptz concedida_em
    }
    lancamentos_financeiros {
        uuid id PK
        uuid tenant_id FK
        uuid membro_id FK "dono do livro"
        varchar tipo "RECEITA ou DESPESA"
        bigint valor_centavos
        date competencia
        varchar categoria
        varchar descricao
        uuid agendamento_id FK "opcional"
    }
    convites_equipe {
        uuid id PK
        uuid tenant_id FK
        varchar token_hash
        varchar papel
        timestamptz expira_em
        timestamptz aceito_em
    }
    clientes {
        uuid id PK
        uuid usuario_id FK "NULL para balcão"
        uuid tenant_origem_id FK "NULL se cadastro próprio"
        varchar nome
        varchar telefone
    }
    servicos {
        uuid id PK
        uuid tenant_id FK
        varchar nome
        int duracao_min
        bigint preco_centavos
        varchar modalidade
        boolean ativo
    }
    servico_profissional {
        uuid tenant_id FK
        uuid servico_id FK
        uuid membro_id FK
        int duracao_min "múltiplo de 15"
        bigint preco_centavos
        boolean ativo
        varchar comissao_tipo
        bigint comissao_valor
        varchar comissao_base
    }
    jornadas {
        uuid id PK
        uuid tenant_id FK
        uuid membro_id FK
        smallint dia_semana
        time inicio
        time fim
    }
    intervalos_jornada {
        uuid id PK
        uuid jornada_id FK
        time inicio
        time fim
    }
    bloqueios {
        uuid id PK
        uuid tenant_id FK
        uuid membro_id FK
        tstzrange periodo
        varchar motivo
    }
    agendamentos {
        uuid id PK
        uuid tenant_id FK
        uuid cliente_id FK
        uuid membro_id FK
        uuid servico_id FK
        tstzrange periodo
        varchar status
        timestamptz reserva_expira_em
        bigint valor_centavos
        jsonb snapshot
        varchar canal_origem
        bigint versao
    }
    historico_agendamento {
        uuid id PK
        uuid agendamento_id FK
        varchar status_anterior
        varchar status_novo
        uuid autor_usuario_id
        varchar motivo
        varchar correlation_id
        timestamptz ocorrido_em
    }

    usuarios ||--o{ membros_equipe : "atua em"
    prestadores ||--o{ membros_equipe : "tem"
    membros_equipe ||--|{ membro_papeis : "possui"
    membros_equipe ||--o{ membro_permissoes : "recebe"
    membros_equipe ||--o{ lancamentos_financeiros : "registra"
    prestadores ||--o{ convites_equipe : "emite"
    categorias ||--o{ prestadores : "classifica"
    prestadores ||--o{ enderecos : "localiza"
    clientes ||--o{ enderecos : "possui"
    usuarios |o--o{ clientes : "pode ser"
    prestadores ||--o{ servicos : "oferece"
    servicos ||--o{ servico_profissional : "habilita"
    membros_equipe ||--o{ servico_profissional : "executa"
    membros_equipe ||--o{ jornadas : "trabalha"
    jornadas ||--o{ intervalos_jornada : "pausa"
    membros_equipe ||--o{ bloqueios : "bloqueia"
    prestadores ||--o{ agendamentos : "recebe"
    clientes ||--o{ agendamentos : "faz"
    membros_equipe ||--o{ agendamentos : "atende"
    servicos ||--o{ agendamentos : "contratado"
    agendamentos ||--o{ historico_agendamento : "registra"
```
