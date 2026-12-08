package com.starter.core.modules.tenant;

import com.starter.core.infrastructure.mongodb.BaseDocument;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "tenants")
public class Tenant extends BaseDocument {

    private String code;
    private String name;
    private boolean active = true;
    private Set<String> allowedDomains = new LinkedHashSet<>();
}
