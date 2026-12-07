package br.com.nepher.tenant.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.MemberPermission;
import br.com.nepher.tenant.MemberRole;

class MemberTest {

    private static final Instant NOW = Instant.parse("2026-12-07T13:00:00Z");

    @Test
    void professionalJoinsWithAllOwnAgendaPermissionsExceptWorkingHours() {
        Member member = join(MemberRole.PROFISSIONAL);

        assertThat(member.getPermissions()).containsExactlyInAnyOrder(
                MemberPermission.AGENDA_EDITAR, MemberPermission.AGENDA_CANCELAR, MemberPermission.AGENDA_REMARCAR,
                MemberPermission.AGENDA_BLOQUEAR, MemberPermission.CLIENTES_VISUALIZAR,
                MemberPermission.SERVICOS_AJUSTAR, MemberPermission.FINANCEIRO_PROPRIO);
        assertThat(member.getPermissions()).doesNotContain(MemberPermission.JORNADA_GERENCIAR);
    }

    @Test
    void adminJoinsWithoutTeamFinanceVisibility() {
        Member member = join(MemberRole.ADMIN);

        assertThat(member.getPermissions()).isEmpty();
        assertThat(member.isActiveAdmin()).isTrue();
    }

    @Test
    void permissionMustMatchMemberRoles() {
        Member professional = join(MemberRole.PROFISSIONAL);

        assertThatThrownBy(() -> professional.replacePermissions(
                Set.of(MemberPermission.FINANCEIRO_EQUIPE_VISUALIZAR), NOW))
                .isInstanceOf(NepherException.BusinessRuleViolation.class);
    }

    @Test
    void removingRoleRemovesItsPermissionsAndAddingRoleGrantsDefaults() {
        Member member = join(MemberRole.ADMIN);
        member.replacePermissions(Set.of(MemberPermission.FINANCEIRO_EQUIPE_VISUALIZAR), NOW);

        member.replaceRoles(EnumSet.of(MemberRole.PROFISSIONAL), NOW);

        assertThat(member.getRoles()).containsExactly(MemberRole.PROFISSIONAL);
        assertThat(member.getPermissions())
                .doesNotContain(MemberPermission.FINANCEIRO_EQUIPE_VISUALIZAR)
                .contains(MemberPermission.AGENDA_EDITAR);
    }

    @Test
    void reactivationResetsRolesAndPermissions() {
        Member member = join(MemberRole.PROFISSIONAL);
        member.replacePermissions(Set.of(), NOW);
        member.deactivate(NOW);

        member.reactivate(EnumSet.of(MemberRole.PROFISSIONAL), NOW);

        assertThat(member.isActive()).isTrue();
        assertThat(member.getPermissions()).contains(MemberPermission.AGENDA_CANCELAR);
    }

    @Test
    void cannotDeactivateTwice() {
        Member member = join(MemberRole.PROFISSIONAL);
        member.deactivate(NOW);
        assertThatThrownBy(() -> member.deactivate(NOW)).isInstanceOf(NepherException.Conflict.class);
    }

    private static Member join(MemberRole role) {
        return Member.join(UUID.randomUUID(), UUID.randomUUID(), EnumSet.of(role), NOW);
    }
}
