package com.starter.core.infrastructure.email;

import com.starter.core.config.AppProperties;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;
    private final AppProperties appProperties;

    public String render(String templateName, Map<String, Object> variables) {
        Context context = new Context();
        context.setVariable("appName", appProperties.getName());
        if (variables != null) {
            variables.forEach(context::setVariable);
        }
        return templateEngine.process("email/" + templateName, context);
    }
}
