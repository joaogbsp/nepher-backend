package br.com.nepher.tenant.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.nepher.shared.NepherException;

class TenantStatusTransitionTest {

    private static final Instant NOW = Instant.parse("2026-12-07T13:00:00Z");

    @Test
    void newTenantStartsPendingApproval() {
        assertThat(newTenant().getStatus()).isEqualTo(TenantStatus.PENDENTE_APROVACAO);
    }

    @Test
    void fullModerationCycle() {
        Tenant tenant = newTenant();
        tenant.apply(StatusAction.REQUEST_CHANGES, "Envie o alvará", NOW);
        assertThat(tenant.getStatus()).isEqualTo(TenantStatus.COMPLEMENTACAO_SOLICITADA);
        assertThat(tenant.getStatusReason()).isEqualTo("Envie o alvará");

        tenant.apply(StatusAction.RESUBMIT, null, NOW);
        tenant.apply(StatusAction.APPROVE, null, NOW);
        tenant.apply(StatusAction.SUSPEND, "Reclamações", NOW);
        tenant.apply(StatusAction.REACTIVATE, "Regularizado", NOW);
        tenant.apply(StatusAction.BLOCK, "Fraude", NOW);

        assertThat(tenant.getStatus()).isEqualTo(TenantStatus.BLOQUEADO);
        assertThat(tenant.isBlocked()).isTrue();
    }

    @Test
    void rejectsTransitionsOutsideTheMatrix() {
        Tenant tenant = newTenant();
        assertThatThrownBy(() -> tenant.apply(StatusAction.SUSPEND, "x", NOW))
                .isInstanceOf(NepherException.Conflict.class);
        tenant.apply(StatusAction.APPROVE, null, NOW);
        assertThatThrownBy(() -> tenant.apply(StatusAction.APPROVE, null, NOW))
                .isInstanceOf(NepherException.Conflict.class);
        tenant.apply(StatusAction.BLOCK, "x", NOW);
        assertThatThrownBy(() -> tenant.apply(StatusAction.BLOCK, "x", NOW))
                .isInstanceOf(NepherException.Conflict.class);
    }

    @Test
    void requiresReasonForRestrictiveActions() {
        Tenant tenant = newTenant();
        assertThatThrownBy(() -> tenant.apply(StatusAction.REQUEST_CHANGES, "   ", NOW))
                .isInstanceOf(NepherException.BusinessRuleViolation.class);
        assertThat(tenant.getStatus()).isEqualTo(TenantStatus.PENDENTE_APROVACAO);
    }

    @Test
    void establishmentRequiresCnpj() {
        assertThatThrownBy(() -> Tenant.register(TenantType.ESTABELECIMENTO, "Salão", null, "52998224725",
                UUID.randomUUID(), "America/Fortaleza", UUID.randomUUID(), NOW))
                .isInstanceOf(NepherException.BusinessRuleViolation.class);
    }

    private static Tenant newTenant() {
        return Tenant.register(TenantType.AUTONOMO, "Barbearia do Zé", null, "52998224725", UUID.randomUUID(),
                "America/Fortaleza", UUID.randomUUID(), NOW);
    }
}
