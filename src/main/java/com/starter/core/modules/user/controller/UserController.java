package com.starter.core.modules.user.controller;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.common.response.ApiResponse;
import com.starter.core.modules.user.dto.request.AssignRolesRequest;
import com.starter.core.modules.user.dto.request.CreateUserRequest;
import com.starter.core.modules.user.dto.request.UpdateUserRequest;
import com.starter.core.modules.user.dto.request.UserSearchRequest;
import com.starter.core.modules.user.dto.response.UserResponse;
import com.starter.core.modules.user.service.UserService;
import com.starter.core.security.principal.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.ROUTE_USERS)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAuthority('users.read')")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> searchUsers(
            @Valid @ModelAttribute UserSearchRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(userService.searchUsers(request)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('users.read')")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('users.create')")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal AuthenticatedUser actor) {
        UserResponse created = userService.createUser(request, actor);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "User created successfully"));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('users.update')")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable String id, @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(
                ApiResponse.ok(userService.updateUser(id, request), "User updated successfully"));
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('users.assign-role')")
    public ResponseEntity<ApiResponse<UserResponse>> assignRoles(
            @PathVariable String id,
            @Valid @RequestBody AssignRolesRequest request,
            @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.ok(
                ApiResponse.ok(
                        userService.assignRoles(id, request.roleIds(), actor),
                        "Roles assigned successfully"));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('users.update')")
    public ResponseEntity<ApiResponse<UserResponse>> updateStatus(
            @PathVariable String id,
            @Valid @RequestBody AssignRolesRequest.StatusChangeRequest request) {
        return ResponseEntity.ok(
                ApiResponse.ok(
                        userService.updateStatus(id, request.status()),
                        "User status updated successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('users.delete')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable String id, @AuthenticationPrincipal AuthenticatedUser actor) {
        userService.softDeleteUser(id, actor.getUserId());
        return ResponseEntity.ok(ApiResponse.ok(null, "User deleted successfully"));
    }
}
