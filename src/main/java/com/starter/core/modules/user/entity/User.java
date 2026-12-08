package com.starter.core.modules.user.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import com.starter.core.infrastructure.mongodb.SoftDeletable;
import com.starter.core.modules.user.enums.UserStatus;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "users")
public class User extends BaseDocument implements SoftDeletable {

    private String firstName;
    private String lastName;
    private String displayName;
    private String email;
    private String normalizedEmail;
    private String mobileNumber;
    private String passwordHash;
    private String avatarFileId;
    private Set<String> roleIds = new LinkedHashSet<>();
    private UserStatus status = UserStatus.ACTIVE;
    private boolean emailVerified = false;
    private boolean mobileVerified = false;
    private Instant lastLoginAt;
    private Instant passwordChangedAt;
    private String tenantId;

    private boolean deleted = false;
    private Instant deletedAt;
    private String deletedBy;
}
