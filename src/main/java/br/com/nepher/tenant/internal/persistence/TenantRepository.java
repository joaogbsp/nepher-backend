package br.com.nepher.tenant.internal.persistence;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.com.nepher.tenant.internal.domain.Tenant;
import br.com.nepher.tenant.internal.domain.TenantStatus;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    /**
     * Trava a linha do prestador. Usado para serializar alterações de equipe (ex.: impedir que dois
     * administradores se desativem ao mesmo tempo e deixem o tenant sem nenhum).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tenant t where t.id = :id")
    Optional<Tenant> findByIdForUpdate(@Param("id") UUID id);

    Page<Tenant> findByStatus(TenantStatus status, Pageable pageable);
}
