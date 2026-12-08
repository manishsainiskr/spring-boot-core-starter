package com.starter.core.modules.role.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "roles")
public class Role extends BaseDocument {

    private String name;
    private String code;
    private String description;
    private Set<String> permissionIds = new LinkedHashSet<>();
    private boolean systemRole = false;
    private boolean active = true;
}
