package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ForbiddenException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.AppUserStatus;
import com.rubsaltech.smartdine.platform.Branch;
import com.rubsaltech.smartdine.platform.UserRoleAssignment;
import com.rubsaltech.smartdine.platform.dto.InviteUserRequest;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.repository.BranchRepository;
import com.rubsaltech.smartdine.platform.repository.UserRoleAssignmentRepository;
import com.rubsaltech.smartdine.security.CurrentUser;
import com.rubsaltech.smartdine.security.Role;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BO-02: invite users and assign branch-scoped permissions; revoked users lose access. */
@Service
public class UserService {

    private final AppUserRepository appUserRepository;
    private final UserRoleAssignmentRepository userRoleAssignmentRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository appUserRepository,
                        UserRoleAssignmentRepository userRoleAssignmentRepository,
                        BranchRepository branchRepository,
                        PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.userRoleAssignmentRepository = userRoleAssignmentRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Stamped into whichever tenant is current on {@code TenantContext} at call
     * time - no explicit tenantId parameter, so bootstrapping a brand new
     * tenant's first Owner (see TenantService#onboard) and a Manager inviting a
     * teammate into their own tenant both go through the same path.
     */
    @Transactional
    public AppUser provisionUser(String email, String fullName, String rawPassword, Role role, UUID branchId) {
        if (appUserRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new BadRequestException("A user with this email already exists");
        }

        AppUser user = new AppUser();
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setStatus(AppUserStatus.ACTIVE);
        user = appUserRepository.save(user);

        Branch branch = branchId != null
                ? branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"))
                : null;
        userRoleAssignmentRepository.save(new UserRoleAssignment(user, branch, role));

        return user;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public AppUser invite(InviteUserRequest request) {
        return provisionUser(request.email(), request.fullName(), request.initialPassword(),
                request.role(), request.branchId());
    }

    /** BO-02: replace a user's role assignments with a single role (optionally branch-scoped). */
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public AppUser changeRole(UUID userId, Role role, UUID branchId) {
        AppUser user = appUserRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        if (role == Role.PLATFORM_ADMIN || role == Role.DEVICE || role == Role.CUSTOMER) {
            throw new BadRequestException("That role cannot be assigned to staff");
        }
        if (userId.equals(CurrentUser.get().userId())) {
            throw new BadRequestException("You cannot change your own role");
        }
        if (role == Role.OWNER && CurrentUser.get().role() != Role.OWNER) {
            throw new ForbiddenException("Only an owner can grant the owner role");
        }
        Branch branch = branchId != null
                ? branchRepository.findById(branchId).orElseThrow(() -> new NotFoundException("Branch not found"))
                : null;
        userRoleAssignmentRepository.deleteAll(userRoleAssignmentRepository.findAllByUserId(userId));
        userRoleAssignmentRepository.flush();
        userRoleAssignmentRepository.save(new UserRoleAssignment(user, branch, role));
        return user;
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional
    public AppUser revoke(UUID userId) {
        AppUser user = appUserRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        user.setStatus(AppUserStatus.REVOKED);
        return appUserRepository.save(user);
    }

    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Transactional(readOnly = true)
    public List<AppUser> listForCurrentTenant(UUID tenantId) {
        return appUserRepository.findAllByTenantId(tenantId);
    }

    @Transactional(readOnly = true)
    public List<UserRoleAssignment> rolesFor(UUID userId) {
        return userRoleAssignmentRepository.findAllByUserId(userId);
    }
}
