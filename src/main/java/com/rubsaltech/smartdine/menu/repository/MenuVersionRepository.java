package com.rubsaltech.smartdine.menu.repository;

import com.rubsaltech.smartdine.menu.MenuVersion;
import com.rubsaltech.smartdine.menu.MenuVersionStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuVersionRepository extends JpaRepository<MenuVersion, UUID> {
    Optional<MenuVersion> findByTenantIdAndStatus(UUID tenantId, MenuVersionStatus status);

    Optional<MenuVersion> findTopByTenantIdOrderByVersionNumberDesc(UUID tenantId);

    /**
     * Holds a per-tenant lock until the transaction ends, so two requests arriving together
     * (e.g. the back office reloading items and categories right after a publish) can't both
     * create a new draft.
     */
    @org.springframework.data.jpa.repository.Query(
            value = "select 1 from (select pg_advisory_xact_lock(hashtextextended(cast(:tenantId as text), 7101))) l",
            nativeQuery = true)
    Integer lockDraftCreation(@org.springframework.data.repository.query.Param("tenantId") UUID tenantId);
}
