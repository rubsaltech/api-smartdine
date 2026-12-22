package com.rubsaltech.smartdine.platform.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.rubsaltech.smartdine.platform.Tenant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    /** False when the business was suspended from the SmartDine console (or does not exist). */
    @Query("select count(t) > 0 from Tenant t where t.id = :id and t.status = com.rubsaltech.smartdine.platform.TenantStatus.ACTIVE")
    boolean isActive(@Param("id") UUID id);
}
