package br.com.nepher.tenant.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.MemberRole;

class InvitationTest {

    private static final Instant NOW = Instant.parse("2026-12-07T13:00:00Z");
    private static final String HASH = "a".repeat(64);

    @Test
    void singleUse() {
        Invitation invitation = issue(null);
        invitation.markAccepted(UUID.randomUUID(), NOW);

        assertThatThrownBy(() -> invitation.markAccepted(UUID.randomUUID(), NOW))
                .isInstanceOf(NepherException.Conflict.class)
                .extracting(e -> ((NepherException) e).code()).isEqualTo("INVITATION_ALREADY_USED");
    }

    @Test
    void expiresAtTheInstantOfExpiration() {
        Invitation invitation = issue(null);

        assertThatThrownBy(() -> invitation.ensureAcceptable(NOW.plus(Duration.ofDays(7))))
                .extracting(e -> ((NepherException) e).code()).isEqualTo("INVITATION_EXPIRED");
        assertThat(invitation.displayStatus(NOW.plus(Duration.ofDays(8)))).isEqualTo("EXPIRADO");
    }

    @Test
    void revokedCannotBeAccepted() {
        Invitation invitation = issue(null);
        invitation.revoke(NOW);

        assertThatThrownBy(() -> invitation.ensureAcceptable(NOW))
                .extracting(e -> ((NepherException) e).code()).isEqualTo("INVITATION_REVOKED");
    }

    @Test
    void emailRestrictionRequiresSameVerifiedEmail() {
        Invitation invitation = issue("Maria@Example.com");

        assertThat(invitation.acceptsEmail("maria@example.com", true)).isTrue();
        assertThat(invitation.acceptsEmail("maria@example.com", false)).isFalse();
        assertThat(invitation.acceptsEmail("outra@example.com", true)).isFalse();
        assertThat(issue(null).acceptsEmail(null, false)).isTrue();
    }

    private static Invitation issue(String email) {
        return Invitation.issue(UUID.randomUUID(), MemberRole.PROFISSIONAL, email, HASH,
                NOW.plus(Duration.ofDays(7)), UUID.randomUUID(), NOW);
    }
}
