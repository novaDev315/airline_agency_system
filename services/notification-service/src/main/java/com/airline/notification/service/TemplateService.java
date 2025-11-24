package com.airline.notification.service;

import com.airline.notification.template.TemplateRenderer;
import com.airline.notification.template.TemplateType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Service for processing notification templates.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TemplateService {

    private final TemplateRenderer templateRenderer;

    /**
     * Renders an email template with variables.
     *
     * @param templateType the template type
     * @param variables the template variables
     * @return rendered HTML content
     */
    public String renderEmailTemplate(TemplateType templateType, Map<String, Object> variables) {
        log.debug("Rendering email template: {} with variables: {}", templateType, variables);
        return templateRenderer.renderEmailTemplate(templateType, variables);
    }

    /**
     * Renders an SMS template with variables.
     *
     * @param template the SMS template string
     * @param variables the template variables
     * @return rendered SMS content
     */
    public String renderSmsTemplate(String template, Map<String, Object> variables) {
        log.debug("Rendering SMS template with variables: {}", variables);
        return templateRenderer.renderSmsTemplate(template, variables);
    }

    /**
     * Gets the default subject for a template type.
     *
     * @param templateType the template type
     * @return the default subject
     */
    public String getDefaultSubject(TemplateType templateType) {
        return templateType.getDefaultSubject();
    }
}
