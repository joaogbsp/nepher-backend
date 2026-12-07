package br.com.nepher.tenant;

import java.util.EnumSet;
import java.util.Set;

/**
 * Permissões granulares (permissions-matrix v3, RN-NEPHER-01).
 *
 * <p>Cada permissão se aplica a um papel e tem um padrão de concessão ao entrar na equipe. Profissionais
 * entram com todas as permissões da própria agenda, exceto {@link #JORNADA_GERENCIAR}.
 */
public enum MemberPermission {

    AGENDA_EDITAR(MemberRole.PROFISSIONAL, true),
    AGENDA_CANCELAR(MemberRole.PROFISSIONAL, true),
    AGENDA_REMARCAR(MemberRole.PROFISSIONAL, true),
    AGENDA_BLOQUEAR(MemberRole.PROFISSIONAL, true),
    CLIENTES_VISUALIZAR(MemberRole.PROFISSIONAL, true),
    SERVICOS_AJUSTAR(MemberRole.PROFISSIONAL, true),
    FINANCEIRO_PROPRIO(MemberRole.PROFISSIONAL, true),
    JORNADA_GERENCIAR(MemberRole.PROFISSIONAL, false),

    /** Permite ao administrador ler (nunca alterar) os livros financeiros dos profissionais, com auditoria. */
    FINANCEIRO_EQUIPE_VISUALIZAR(MemberRole.ADMIN, false);

    private final MemberRole appliesTo;
    private final boolean grantedByDefault;

    MemberPermission(MemberRole appliesTo, boolean grantedByDefault) {
        this.appliesTo = appliesTo;
        this.grantedByDefault = grantedByDefault;
    }

    public MemberRole appliesTo() {
        return appliesTo;
    }

    public boolean grantedByDefault() {
        return grantedByDefault;
    }

    /** Permissões concedidas automaticamente a quem entra com os papéis informados. */
    public static Set<MemberPermission> defaultsFor(Set<MemberRole> roles) {
        Set<MemberPermission> defaults = EnumSet.noneOf(MemberPermission.class);
        for (MemberPermission permission : values()) {
            if (permission.grantedByDefault && roles.contains(permission.appliesTo)) {
                defaults.add(permission);
            }
        }
        return defaults;
    }
}
