package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ainexus.nexusgateway.exception.NexusException;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests that blanks are filled in, and that a missing input is refused. */
class PromptRendererTest {

    private final PromptRenderer renderer = new PromptRenderer();

    @Test
    void fillsEveryVariable() {
        String result = renderer.render("Headcount {{headcount}}, change {{change}}.",
                Map.of("headcount", "120", "change", "+6%"));

        assertThat(result).isEqualTo("Headcount 120, change +6%.");
    }

    @Test
    void rejectsAMissingInputAndNamesIt() {
        assertThatThrownBy(() -> renderer.render("Salary {{avgSalary}}", Map.of()))
                .isInstanceOf(NexusException.class)
                .hasMessage("Missing input: avgSalary");
    }

    @Test
    void keepsDollarSignsInValues() {
        // $ has a special meaning in regex replacements, so it must be escaped
        String result = renderer.render("Pay {{pay}}", Map.of("pay", "$100"));

        assertThat(result).isEqualTo("Pay $100");
    }
}
