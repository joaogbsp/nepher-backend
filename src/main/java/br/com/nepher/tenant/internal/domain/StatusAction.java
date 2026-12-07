package br.com.nepher.tenant.internal.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Transições de status do prestador. Cada ação tem origem permitida, destino e exigência de
 * justificativa. Não existe "mudar status" genérico.
 *
 * <pre>
 * PENDENTE_APROVACAO        --APPROVE-->          APROVADO
 * PENDENTE_APROVACAO        --REQUEST_CHANGES-->  COMPLEMENTACAO_SOLICITADA
 * COMPLEMENTACAO_SOLICITADA --RESUBMIT-->         PENDENTE_APROVACAO   (feita pelo próprio prestador)
 * APROVADO                  --SUSPEND-->          SUSPENSO
 * SUSPENSO | BLOQUEADO      --REACTIVATE-->       APROVADO
 * qualquer, exceto BLOQUEADO --BLOCK-->           BLOQUEADO
 * </pre>
 */
public enum StatusAction {

    APPROVE(TenantStatus.APROVADO, EnumSet.of(TenantStatus.PENDENTE_APROVACAO), false),
    REQUEST_CHANGES(TenantStatus.COMPLEMENTACAO_SOLICITADA, EnumSet.of(TenantStatus.PENDENTE_APROVACAO), true),
    RESUBMIT(TenantStatus.PENDENTE_APROVACAO, EnumSet.of(TenantStatus.COMPLEMENTACAO_SOLICITADA), false),
    SUSPEND(TenantStatus.SUSPENSO, EnumSet.of(TenantStatus.APROVADO), true),
    REACTIVATE(TenantStatus.APROVADO, EnumSet.of(TenantStatus.SUSPENSO, TenantStatus.BLOQUEADO), true),
    BLOCK(TenantStatus.BLOQUEADO, EnumSet.complementOf(EnumSet.of(TenantStatus.BLOQUEADO)), true);

    private final TenantStatus target;
    private final Set<TenantStatus> allowedFrom;
    private final boolean reasonRequired;

    StatusAction(TenantStatus target, Set<TenantStatus> allowedFrom, boolean reasonRequired) {
        this.target = target;
        this.allowedFrom = allowedFrom;
        this.reasonRequired = reasonRequired;
    }

    public TenantStatus target() {
        return target;
    }

    public boolean allowedFrom(TenantStatus current) {
        return allowedFrom.contains(current);
    }

    public boolean reasonRequired() {
        return reasonRequired;
    }
}
