package com.starter.core.modules.permission.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "permissions")
public class Permission extends BaseDocument {

    private String code;
    private String name;
    private String description;
    private String module;
    private String action;
    private boolean active = true;
}
