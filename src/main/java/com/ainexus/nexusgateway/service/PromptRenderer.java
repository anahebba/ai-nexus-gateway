package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.exception.NexusException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class PromptRenderer {

    private static final Pattern VARIABLE = Pattern.compile("\\{\\{(\\w+)}}");

    public String render(String template, Map<String, String> inputs) {
        return VARIABLE.matcher(template).replaceAll(match -> {
            String value = inputs.get(match.group(1));
            if (value == null) {
                throw new NexusException(400, "MISSING_INPUT",
                        "Missing input: " + match.group(1));
            }
            return Matcher.quoteReplacement(value);
        });
    }
}