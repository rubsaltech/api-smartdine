package com.rubsaltech.smartdine.platform.repository;

import com.rubsaltech.smartdine.platform.UserRoleAssignment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleAssignmentRepository extends JpaRepository<UserRoleAssignment, UUID> {
    List<UserRoleAssignment> findAllByUserId(UUID userId);
}
