package br.com.nepher.tenant.internal.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.nepher.tenant.MemberRole;
import br.com.nepher.tenant.internal.domain.Member;
import br.com.nepher.tenant.internal.domain.MemberStatus;

/** Consultas sempre escopadas por tenant (ADR-003): não há busca de membro só por id. */
public interface MemberRepository extends JpaRepository<Member, UUID> {

    @EntityGraph(attributePaths = {"roles", "permissions"})
    Optional<Member> findByTenantIdAndUserId(UUID tenantId, UUID userId);

    @EntityGraph(attributePaths = {"roles", "permissions"})
    Optional<Member> findByIdAndTenantId(UUID id, UUID tenantId);

    @EntityGraph(attributePaths = {"roles", "permissions"})
    List<Member> findByTenantIdOrderByCreatedAtAsc(UUID tenantId);

    @EntityGraph(attributePaths = {"roles", "permissions"})
    List<Member> findByUserIdAndStatusOrderByCreatedAtAsc(UUID userId, MemberStatus status);

    @Query("""
            select count(distinct m) from Member m join m.roles r
            where m.tenantId = :tenantId and m.status = :status and r = :role
            """)
    long countByTenantAndStatusAndRole(@Param("tenantId") UUID tenantId,
                                       @Param("status") MemberStatus status,
                                       @Param("role") MemberRole role);
}
