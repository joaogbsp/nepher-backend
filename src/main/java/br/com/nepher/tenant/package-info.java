/**
 * Prestadores (tenants), categorias, equipe, papéis, permissões granulares e convites (Fase 3).
 *
 * <p>Os módulos {@code tenant} e {@code team} do prompt-mestre foram unidos: criar um prestador já
 * cria o administrador dele, e toda rota de prestador precisa do vínculo de equipe para autorizar.
 * Separados, os dois módulos dependeriam um do outro.
 *
 * <p>API pública:
 * <ul>
 *   <li>{@link br.com.nepher.tenant.TenantAccess}: autorização contextual por tenant, usada por
 *       todos os módulos com dados de prestador;</li>
 *   <li>{@link br.com.nepher.tenant.TenantMembership}, {@link br.com.nepher.tenant.MemberRole},
 *       {@link br.com.nepher.tenant.MemberPermission}.</li>
 * </ul>
 */
@ApplicationModule(displayName = "Tenant & Team")
package br.com.nepher.tenant;

import org.springframework.modulith.ApplicationModule;
