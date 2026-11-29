# ADR-008 — Spring Boot 4.1 em vez de Spring Boot 3

- **Status:** aceito (aprovado pelo responsável do projeto em 27/11/2026)
- **Data:** 2026-11-27

## Contexto

O PM (§5) e o DR (§6) pedem Spring Boot 3. Em 27/11/2026:

- Spring Boot 3.5 (última linha 3.x) teve o último release OSS (3.5.16) em 25/06/2026 e saiu do suporte OSS em 30/06/2026; correções de segurança públicas cessaram.
- Spring Boot 4.0 sai do suporte OSS em dezembro de 2026.
- Spring Boot 4.1 (lançado em 10/06/2026) tem suporte OSS até julho de 2027; 4.1.2 é um patch confirmado.
- Spring Boot 4.2.0 saiu em 19/11/2026, mas o Spring Modulith compatível (2.2) estava em RC na última verificação.
- O `pom.xml` original do repositório já usava 4.2.0.

## Decisão

| Componente | Versão |
|---|---|
| Java | 21 LTS |
| Spring Boot | **4.1.2** |
| Spring Modulith | **2.1.2** (linha 2.1 compilada contra Boot 4.1) |
| springdoc-openapi | **3.1.1** (linha 3.x para Boot 4) |
| Keycloak | **26.8.2** |
| PostgreSQL | 16 (imagem `postgis/postgis:16-3.5`) |

## Consequências

- Diferenças em relação ao Boot 3: starters modulares (`spring-boot-starter-webmvc`, `-flyway`, `-security-oauth2-resource-server`), Jackson 3 (`tools.jackson.*`), anotações de teste em pacotes novos, `@MockitoBean` no lugar de `@MockBean`.
- **Upgrade para 4.2** quando o Spring Modulith 2.2 GA estiver publicado, antes de julho de 2027.
- As versões acima **não foram validadas por build** nesta sessão (sem acesso ao Maven Central). O primeiro `./mvnw clean verify` confirma a resolução; se alguma não existir, ajustar para o patch mais próximo da mesma linha.
