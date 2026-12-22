package com.rubsaltech.smartdine.platform.repository;

import com.rubsaltech.smartdine.platform.AppUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
    /** Called before TenantContext is set (login) - resolves root and searches globally. */
    Optional<AppUser> findByEmailIgnoreCase(String email);

    List<AppUser> findAllByTenantId(UUID tenantId);
}
