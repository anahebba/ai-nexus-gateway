package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.exception.NexusException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Step 4 of every call: fills the {{blanks}} in a prompt with the inputs of the caller.
 * Example: "Headcount {{headcount}}" with headcount = 120 becomes "Headcount 120".
 */
@Component
public class PromptRenderer {

    // Finds a word between double curly brackets, and remembers the word
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{(\\w+)}}");

    public String render(String template, Map<String, String> inputs) {
        return VARIABLE.matcher(template).replaceAll(match -> {
            String value = inputs.get(match.group(1));
            // Stop here, so the AI never has to guess a missing value
            if (value == null) {
                throw new NexusException(400, "MISSING_INPUT",
                        "Missing input: " + match.group(1));
            }
            // Keeps a $ in the value as a normal character
            return Matcher.quoteReplacement(value);
        });
    }
}
