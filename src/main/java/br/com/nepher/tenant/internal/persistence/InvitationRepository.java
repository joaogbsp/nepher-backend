package br.com.nepher.tenant.internal.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.nepher.tenant.internal.domain.Invitation;

public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

    /** Trava o convite: dois aceites simultâneos do mesmo token são serializados e só um vence. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invitation i where i.tokenHash = :tokenHash")
    Optional<Invitation> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    Optional<Invitation> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Invitation> findTop100ByTenantIdOrderByCreatedAtDesc(UUID tenantId);
}
