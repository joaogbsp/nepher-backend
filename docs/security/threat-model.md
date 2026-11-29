# Modelo de ameaças (inicial)

Referência: OWASP API Security Top 10 (2023). Revisado a cada fase.

| # | Ameaça | Onde | Mitigação | Estado |
|---|---|---|---|---|
| API1 | BOLA — acessar agendamento/pedido de outro cliente ou tenant | Todas as rotas com ID | Consulta sempre escopada por tenant e dono; 404 para recurso alheio; testes de isolamento | Planejado (Fase 3+) |
| API2 | Autenticação quebrada — token de outro client, adulterado, expirado | Resource Server | JWKS + `iss` + `aud=nepher-api` + `exp`; RS256; sem ROPC; testes `JwtValidationTest` | Código escrito |
| API3 | Exposição de propriedades / mass assignment | DTOs | Records de request com campos explícitos; entidades JPA nunca expostas; `PATCH /me` só aceita nome e telefone | Parcial |
| API4 | Consumo irrestrito de recursos | Busca, disponibilidade, OTP | Paginação com teto, limite de intervalo de datas, rate limit (Redis) em OTP, convites e criação de reserva | Planejado |
| API5 | Autorização de função quebrada | `/admin`, gestão de equipe | Role global + permissão contextual + MFA | Parcial |
| API6 | Abuso de fluxo de negócio — reservas falsas segurando agenda | Reserva temporária | Expiração curta, limite de reservas pendentes por cliente, RN06 | Planejado |
| API7 | SSRF | URLs de foto, webhooks | Uploads por URL assinada própria; sem download de URL arbitrária | Planejado |
| API8 | Configuração insegura | Actuator, Swagger, CORS | Actuator restrito, Swagger desligado em produção, CORS por ambiente, sem stack trace | Código escrito |
| API9 | Inventário de API | Versões | `/api/v1`, OpenAPI gerado | Parcial |
| API10 | Consumo inseguro de APIs de terceiros | Webhooks do gateway | Assinatura, idempotência, anti-replay, verificação de valor/moeda/referência, consulta de status ao gateway | Planejado |

## Ameaças específicas do domínio

| Ameaça | Mitigação |
|---|---|
| Dupla reserva por corrida | Constraint de exclusão no PostgreSQL (ADR-005) |
| Pagamento confirmado após expiração da reserva | Fluxo explícito: não confirma se o horário foi ocupado; abre estorno e registro de conciliação |
| Funcionário desligado mantém acesso | Vínculo verificado no banco a cada requisição |
| Convite reaproveitado ou com papel alterado | Token aleatório de 256 bits, armazenado como hash, uso único, papel gravado no convite |
| Vazamento de OTP ou tokens em log | Logs sanitizados; auditoria sem segredos |
| Fraude de origem comercial para fugir da comissão | Origem definida pelo servidor (endpoint + contexto), nunca por campo enviado pelo cliente |
