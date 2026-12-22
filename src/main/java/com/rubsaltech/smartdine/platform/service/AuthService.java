package com.rubsaltech.smartdine.platform.service;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import com.rubsaltech.smartdine.common.exception.ForbiddenException;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.AppUserStatus;
import com.rubsaltech.smartdine.platform.Device;
import com.rubsaltech.smartdine.platform.DeviceStatus;
import com.rubsaltech.smartdine.platform.UserRoleAssignment;
import com.rubsaltech.smartdine.platform.dto.DeviceLoginRequest;
import com.rubsaltech.smartdine.platform.dto.DeviceLoginResponse;
import com.rubsaltech.smartdine.platform.dto.LoginRequest;
import com.rubsaltech.smartdine.platform.dto.LoginResponse;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.platform.repository.DeviceRepository;
import com.rubsaltech.smartdine.platform.repository.TenantRepository;
import com.rubsaltech.smartdine.platform.repository.UserRoleAssignmentRepository;
import com.rubsaltech.smartdine.security.JwtService;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final UserRoleAssignmentRepository userRoleAssignmentRepository;
    private final DeviceRepository deviceRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TenantRepository tenantRepository;

    public AuthService(AppUserRepository appUserRepository,
                        UserRoleAssignmentRepository userRoleAssignmentRepository,
                        DeviceRepository deviceRepository,
                        PasswordEncoder passwordEncoder,
                        JwtService jwtService,
                        TenantRepository tenantRepository) {
        this.appUserRepository = appUserRepository;
        this.userRoleAssignmentRepository = userRoleAssignmentRepository;
        this.deviceRepository = deviceRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tenantRepository = tenantRepository;
    }

    @Transactional
    public DeviceLoginResponse deviceLogin(DeviceLoginRequest request) {
        Device device = deviceRepository.findById(request.deviceId())
                .orElseThrow(() -> new BadRequestException("Invalid device credentials"));

        if (!passwordEncoder.matches(request.secret(), device.getCredentialHash())) {
            throw new BadRequestException("Invalid device credentials");
        }
        if (device.getStatus() != DeviceStatus.ACTIVE) {
            throw new ForbiddenException("Device has been revoked");
        }
        requireActiveBusiness(device.getTenantId());

        device.setLastHeartbeatAt(Instant.now());

        String token = jwtService.issueDeviceToken(device.getId(), device.getTenantId(), device.getBranch().getId());
        return new DeviceLoginResponse(token, jwtService.expiryFromNow(), device.getId(), device.getTenantId(),
                device.getBranch().getId());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        AppUser user = appUserRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new BadRequestException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadRequestException("Invalid email or password");
        }
        if (user.getStatus() != AppUserStatus.ACTIVE) {
            throw new ForbiddenException("Account is not active");
        }
        requireActiveBusiness(user.getTenantId());

        List<UserRoleAssignment> assignments = userRoleAssignmentRepository.findAllByUserId(user.getId());
        if (assignments.isEmpty()) {
            throw new ForbiddenException("No role assigned to this account");
        }

        UserRoleAssignment selected = selectAssignment(assignments, request.branchId());
        UUID branchId = selected.getBranch() != null ? selected.getBranch().getId() : null;

        String token = jwtService.issueUserToken(user.getId(), user.getTenantId(), branchId, selected.getRole(), user.getEmail());

        return new LoginResponse(token, jwtService.expiryFromNow(), user.getId(), user.getTenantId(),
                branchId, selected.getRole(), user.getFullName());
    }

    private void requireActiveBusiness(UUID tenantId) {
        if (!tenantRepository.isActive(tenantId)) {
            throw new ForbiddenException("This business account is suspended. Please contact SmartDine support.");
        }
    }

    private UserRoleAssignment selectAssignment(List<UserRoleAssignment> assignments, UUID requestedBranchId) {
        if (requestedBranchId != null) {
            return assignments.stream()
                    .filter(a -> a.getBranch() != null && a.getBranch().getId().equals(requestedBranchId))
                    .findFirst()
                    .or(() -> assignments.stream().filter(a -> a.getBranch() == null).findFirst())
                    .orElseThrow(() -> new ForbiddenException("No role assigned for the requested branch"));
        }
        if (assignments.size() == 1) {
            return assignments.get(0);
        }
        // Prefer a tenant-wide assignment (e.g. Owner) when the branch wasn't specified and several exist.
        return assignments.stream()
                .filter(a -> a.getBranch() == null)
                .max(Comparator.comparing(UserRoleAssignment::getCreatedAt))
                .orElseThrow(() -> new BadRequestException(
                        "This account has roles in multiple branches; specify branchId to log in"));
    }
}
