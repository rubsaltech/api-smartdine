package com.rubsaltech.smartdine.platform.repository;

import com.rubsaltech.smartdine.platform.Branch;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    List<Branch> findAllByTenantId(UUID tenantId);
}
