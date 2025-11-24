package com.airline.notification.template;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

/**
 * Service for rendering notification templates using Thymeleaf.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TemplateRenderer {

    private final TemplateEngine templateEngine;

    /**
     * Renders an email template with the provided variables.
     *
     * @param templateType the template type
     * @param variables the template variables
     * @return the rendered HTML content
     */
    public String renderEmailTemplate(TemplateType templateType, Map<String, Object> variables) {
        try {
            Context context = new Context();
            if (variables != null) {
                context.setVariables(variables);
            }

            String templateName = "templates/" + templateType.getTemplateFile();
            return templateEngine.process(templateName, context);
        } catch (Exception e) {
            log.error("Error rendering template: {}", templateType, e);
            throw new RuntimeException("Failed to render template: " + templateType, e);
        }
    }

    /**
     * Renders an SMS template with the provided variables.
     * Simple string replacement for SMS templates.
     *
     * @param template the SMS template string
     * @param variables the template variables
     * @return the rendered SMS content
     */
    public String renderSmsTemplate(String template, Map<String, Object> variables) {
        String result = template;
        if (variables != null) {
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                String placeholder = "{{" + entry.getKey() + "}}";
                String value = entry.getValue() != null ? entry.getValue().toString() : "";
                result = result.replace(placeholder, value);
            }
        }
        return result;
    }
}
