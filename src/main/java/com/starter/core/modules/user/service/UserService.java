package com.starter.core.modules.user.service;

import com.starter.core.common.exception.DuplicateResourceException;
import com.starter.core.common.exception.ResourceNotFoundException;
import com.starter.core.common.pagination.PageResponse;
import com.starter.core.config.AppProperties;
import com.starter.core.modules.session.service.SessionService;
import com.starter.core.modules.user.dto.request.CreateUserRequest;
import com.starter.core.modules.user.dto.request.UpdateUserRequest;
import com.starter.core.modules.user.dto.request.UserSearchRequest;
import com.starter.core.modules.user.dto.response.UserResponse;
import com.starter.core.modules.user.entity.User;
import com.starter.core.modules.user.enums.UserStatus;
import com.starter.core.modules.user.mapper.UserMapper;
import com.starter.core.modules.user.repository.UserRepository;
import com.starter.core.security.authorization.PermissionEvaluationService;
import com.starter.core.security.principal.AuthenticatedUser;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("createdAt", "updatedAt", "firstName", "lastName", "email", "status");

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;
    private final PermissionEvaluationService permissionEvaluationService;
    private final SessionService sessionService;
    private final AppProperties appProperties;

    public PageResponse<UserResponse> searchUsers(UserSearchRequest request) {
        Pageable pageable =
                request.toPageable(
                        appProperties.getPagination().getMaxPageSize(), ALLOWED_SORT_FIELDS);

        Criteria criteria = Criteria.where("deleted").is(false);
        if (request.getStatus() != null) {
            criteria = criteria.and("status").is(request.getStatus());
        }
        if (StringUtils.hasText(request.getSearch())) {
            String escaped = Pattern.quote(request.getSearch().trim());
            criteria =
                    new Criteria()
                            .andOperator(
                                    criteria,
                                    new Criteria()
                                            .orOperator(
                                                    Criteria.where("email").regex(escaped, "i"),
                                                    Criteria.where("firstName").regex(escaped, "i"),
                                                    Criteria.where("lastName").regex(escaped, "i"),
                                                    Criteria.where("displayName")
                                                            .regex(escaped, "i")));
        }

        Query query = Query.query(criteria).with(pageable);
        List<User> users = mongoTemplate.find(query, User.class);
        long total = mongoTemplate.count(Query.query(criteria), User.class);

        List<UserResponse> responses = users.stream().map(userMapper::toResponse).toList();
        return PageResponse.from(new PageImpl<>(responses, pageable, total));
    }

    public UserResponse getById(String id) {
        return userMapper.toResponse(findActiveUser(id));
    }

    public UserResponse createUser(CreateUserRequest request, AuthenticatedUser actor) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByNormalizedEmailAndDeletedFalse(normalizedEmail)) {
            throw new DuplicateResourceException("A user with this email already exists.");
        }

        Set<String> targetRoleIds =
                request.roleIds() != null ? new LinkedHashSet<>(request.roleIds()) : Set.of();
        if (!targetRoleIds.isEmpty()) {
            permissionEvaluationService.validateRoleAssignmentScope(
                    actor.getRoles(), actor.getPermissions(), targetRoleIds);
        }

        User user = userMapper.toEntity(request);
        user.setEmail(request.email().trim());
        user.setNormalizedEmail(normalizedEmail);
        user.setDisplayName(buildDisplayName(request.firstName(), request.lastName()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRoleIds(targetRoleIds);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordChangedAt(Instant.now());

        return userMapper.toResponse(userRepository.save(user));
    }

    public UserResponse updateUser(String id, UpdateUserRequest request) {
        User user = findActiveUser(id);
        userMapper.updateEntity(request, user);
        if (request.firstName() != null || request.lastName() != null) {
            user.setDisplayName(buildDisplayName(user.getFirstName(), user.getLastName()));
        }
        return userMapper.toResponse(userRepository.save(user));
    }

    public UserResponse assignRoles(String id, Set<String> roleIds, AuthenticatedUser actor) {
        User user = findActiveUser(id);
        permissionEvaluationService.validateRoleAssignmentScope(
                actor.getRoles(), actor.getPermissions(), roleIds);
        permissionEvaluationService.ensureNotRemovingLastSystemAdmin(user, roleIds);
        user.setRoleIds(new LinkedHashSet<>(roleIds));
        return userMapper.toResponse(userRepository.save(user));
    }

    public UserResponse updateStatus(String id, UserStatus nextStatus) {
        User user = findActiveUser(id);
        if (nextStatus == UserStatus.SUSPENDED || nextStatus == UserStatus.LOCKED) {
            permissionEvaluationService.ensureNotRemovingLastSystemAdmin(user, Set.of());
            sessionService.revokeAllUserSessions(user.getId(), "ACCOUNT_STATUS_" + nextStatus);
        }
        user.setStatus(nextStatus);
        return userMapper.toResponse(userRepository.save(user));
    }

    public void softDeleteUser(String id, String actorId) {
        User user = findActiveUser(id);
        permissionEvaluationService.ensureNotRemovingLastSystemAdmin(user, Set.of());
        user.setDeleted(true);
        user.setDeletedAt(Instant.now());
        user.setDeletedBy(actorId);
        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);
        sessionService.revokeAllUserSessions(user.getId(), "USER_DELETED");
    }

    private User findActiveUser(String id) {
        return userRepository
                .findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private String buildDisplayName(String firstName, String lastName) {
        String first = firstName != null ? firstName.trim() : "";
        String last = lastName != null ? lastName.trim() : "";
        return (first + " " + last).trim();
    }
}
