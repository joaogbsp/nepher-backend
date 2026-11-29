# Módulos de aplicação

Pacote base: `br.com.nepher`. Cada subpacote direto é um módulo do Spring Modulith. Tipos no pacote raiz do módulo formam a **API pública**; tudo em `internal` é encapsulado. Outros módulos não podem referenciar `internal` (verificado por `ModularityTests`).

| Módulo | Responsabilidade | API pública (planejada) | Fase | Estado |
|---|---|---|---|---|
| `shared` | Tipos transversais sem regra de domínio: correlation ID, exceções base, Problem Details | `CorrelationId`, `NepherException` e subclasses | 1 | Criado (OPEN) |
| `configuration` | Beans de infraestrutura: `Clock`, OpenAPI | — | 1 | Criado |
| `security` | Resource Server, validação JWT, CORS, entry points, contexto de identidade | `AuthenticatedIdentity`, `AuthenticatedIdentityProvider`, `AccountStatusChecker` | 2 | Criado |
| `identity` | Usuário global, vínculo com Keycloak (`iss`+`sub`), perfil, telefone, consentimentos, solicitações LGPD | `CurrentUser`, `CurrentUserProvider` | 2 | Parcial (perfil e provisionamento) |
| `tenant` | Prestador, perfil comercial, aprovação, configurações e políticas | `TenantFacade`, `TenantApproved` | 3 | Planejado |
| `team` | Membros, papéis, convites, permissões contextuais | `TenantAuthorizationService`, `TenantMembershipService`, `TeamMemberInvited` | 3 | Planejado |
| `customer` | Cliente (com ou sem conta), endereços, favoritos | `CustomerFacade` | 3 | Planejado |
| `catalog` | Categorias, serviços, habilitação de profissionais, comissão profissional configurada | `CatalogFacade` | 4 | Planejado |
| `marketplace` | Consultas públicas (busca, perfil, disponibilidade pública) — só leitura | — | 4 | Planejado |
| `scheduling` | Jornadas, intervalos, bloqueios, disponibilidade, agendamentos, estados, no-show | `AppointmentFacade`, eventos `Appointment*` | 5 | Planejado |
| `inventory` | Produtos, movimentações, reservas de estoque, custo médio | `InventoryFacade` | 6 | Planejado |
| `orders` | Pedidos, itens, vendas de balcão, origem comercial | `OrderFacade`, `OrderCompleted` | 6 | Planejado |
| `payments` | Abstração de gateway, pagamentos, estornos, split, repasses, webhooks, conciliação | `PaymentConfirmed`, `PaymentRefunded` | 7 | Planejado |
| `finance` | Lançamentos, despesas, comissões, indicadores e dashboards | — | 8 | Planejado |
| `notifications` | Push, WhatsApp, e-mail, lembretes, preferências | — (consome eventos) | 5/9 | Planejado |
| `reviews` | Avaliações (Fase 2 do produto) | — | F2 | Planejado |
| `administration` | Operações do admin da plataforma | — | 3/9 | Planejado |
| `storage` | Abstração S3/R2, validação de arquivos, URLs assinadas | `ObjectStorage` | 4 | Planejado |
| `audit` | Registro de auditoria append-only | `AuditRecorder` | 3 | Planejado |

## Estrutura interna de referência

```text
scheduling/
├── package-info.java          @ApplicationModule
├── AppointmentFacade.java     API pública
├── AppointmentConfirmed.java  evento público
└── internal/
    ├── api/                   controllers e DTOs (records)
    ├── application/           serviços de caso de uso, @Transactional
    ├── domain/                entidades, políticas, exceções
    └── persistence/           repositórios Spring Data
```

Camadas só são criadas quando há conteúdo. `identity`, por exemplo, não tem `mapper`: o mapeamento entidade→DTO é um método estático no record de resposta. MapStruct entra quando houver mapeamentos repetitivos que justifiquem a dependência.
