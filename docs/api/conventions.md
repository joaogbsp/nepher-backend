# Convenções da API

- Prefixo `/api/v1`. Mudança incompatível = nova versão.
- Separação de rotas: públicas (`/api/v1/marketplace/**`), autenticadas (`/api/v1/**`), de tenant (`/api/v1/tenants/{tenantId}/**`), admin (`/api/v1/admin/**`) e webhooks (`/api/v1/webhooks/{provider}`).
- JSON em camelCase. Entidades JPA nunca são serializadas (ver "DTOs" abaixo).
- Datas e horas em ISO-8601 com offset (`2026-12-01T13:00:00Z`). O cliente converte para o fuso do prestador, informado no perfil do prestador.
- Dinheiro em centavos inteiros (`priceCents: 4500`) com moeda implícita BRL no MVP.
- Paginação: `?page=0&size=20&sort=campo,asc`. `size` máximo de 100.
- Operações de domínio em vez de PATCH genérico de status: `POST /appointments/{id}/cancel`, não `PATCH {status: CANCELADO}`.
- `Idempotency-Key` (UUID) obrigatório em operações críticas: criar reserva, criar pedido, iniciar pagamento, estornar.
- `X-Correlation-Id` aceito na requisição (8–64 caracteres `[A-Za-z0-9-]`) e sempre devolvido na resposta.

## Erros (RFC 9457)

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "O horário selecionado não está mais disponível.",
  "code": "APPOINTMENT_CONFLICT",
  "correlationId": "6f1c2a8e-3b0e-4b8b-9d4f-0c7e5a1d2b3c"
}
```

Erros de validação incluem `errors: [{field, message}]` e `code: VALIDATION_ERROR`.

| Status | Uso |
|---|---|
| 400 | Formato ou validação de campo |
| 401 | Sem token / token inválido |
| 403 | Sem permissão; conta desativada |
| 404 | Inexistente ou de outro tenant |
| 409 | Conflito de estado/concorrência |
| 422 | Regra de negócio violada |
| 500 | Erro inesperado, sem detalhes internos |

## DTOs

- **Um arquivo por DTO**, em `<modulo>/internal/api/dto/`. Nada de classes "agrupadoras" com vários records aninhados.
- Sempre `record`, com sufixo **`Request`** (entrada) ou **`Response`** (saída). Um DTO nunca serve aos dois sentidos.
- **Request:** só os campos que o cliente pode enviar (proteção contra *mass assignment*) e validação de formato com Bean Validation. Regras de negócio (dígito verificador, existência, estado) ficam no serviço/domínio.
- **Response:** construído por `public static X from(Entidade ...)` no próprio record. Campos sensíveis condicionados ao papel (ex.: CPF/CNPJ só para administrador) são decididos ali, com parâmetro explícito.
- Em `PATCH`, campo `null` = "não alterar".
- Constantes de validação compartilhadas do módulo ficam em `dto/ApiPatterns` (package-private).
- Enums do domínio usados em DTO (ex.: `TenantStatus`) fazem parte do contrato: renomear um valor quebra os clientes.
- MapStruct só quando houver mapeamento repetitivo sem regra; hoje não há.
