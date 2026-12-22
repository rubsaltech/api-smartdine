package com.rubsaltech.smartdine.platform.dto;

import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.AppUserStatus;
import com.rubsaltech.smartdine.security.Role;
import java.util.List;
import java.util.UUID;

public record UserResponse(UUID id, String email, String fullName, AppUserStatus status,
                            List<RoleAssignmentView> roles) {

    public record RoleAssignmentView(UUID branchId, Role role) {}

    public static UserResponse from(AppUser user, List<RoleAssignmentView> roles) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getStatus(), roles);
    }
}
