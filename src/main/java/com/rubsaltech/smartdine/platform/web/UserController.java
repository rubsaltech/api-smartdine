package com.rubsaltech.smartdine.platform.web;

import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.UserRoleAssignment;
import com.rubsaltech.smartdine.platform.dto.InviteUserRequest;
import com.rubsaltech.smartdine.platform.dto.UserResponse;
import com.rubsaltech.smartdine.platform.service.UserService;
import com.rubsaltech.smartdine.security.CurrentUser;
import com.rubsaltech.smartdine.security.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse invite(@Valid @RequestBody InviteUserRequest request) {
        AppUser user = userService.invite(request);
        return toResponse(user);
    }

    public record ChangeRoleRequest(@NotNull Role role,
                                    UUID branchId) {}

    @PutMapping("/{id}/role")
    public UserResponse changeRole(@PathVariable UUID id, @Valid @RequestBody ChangeRoleRequest request) {
        return toResponse(userService.changeRole(id, request.role(), request.branchId()));
    }

    @PostMapping("/{id}/revoke")
    public UserResponse revoke(@PathVariable UUID id) {
        return toResponse(userService.revoke(id));
    }

    @GetMapping
    public List<UserResponse> list() {
        UUID tenantId = CurrentUser.get().tenantId();
        return userService.listForCurrentTenant(tenantId).stream().map(this::toResponse).toList();
    }

    private UserResponse toResponse(AppUser user) {
        List<UserResponse.RoleAssignmentView> roles = userService.rolesFor(user.getId()).stream()
                .map(this::toRoleView)
                .toList();
        return UserResponse.from(user, roles);
    }

    private UserResponse.RoleAssignmentView toRoleView(UserRoleAssignment assignment) {
        UUID branchId = assignment.getBranch() != null ? assignment.getBranch().getId() : null;
        return new UserResponse.RoleAssignmentView(branchId, assignment.getRole());
    }
}
