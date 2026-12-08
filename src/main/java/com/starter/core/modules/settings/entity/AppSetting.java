package com.starter.core.modules.settings.entity;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "settings")
public class AppSetting extends BaseDocument {

    private String key;
    private String value;
    private String description;
    private boolean isPublic = false;
    private String tenantId;
}
