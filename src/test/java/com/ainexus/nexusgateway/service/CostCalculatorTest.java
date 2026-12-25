package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.entity.ModelPrice;
import com.ainexus.nexusgateway.repository.ModelPriceRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Tests the cost calculation, and that an unknown price gives null and not 0. */
class CostCalculatorTest {

    private final ModelPriceRepository prices = mock(ModelPriceRepository.class);
    private final CostCalculator calculator = new CostCalculator(prices);

    @Test
    void calculatesCostFromTokensAndPrice() {
        ModelPrice price = mock(ModelPrice.class);
        when(price.getInputPer1k()).thenReturn(new BigDecimal("0.0001"));
        when(price.getOutputPer1k()).thenReturn(new BigDecimal("0.0005"));
        givenPrice(Optional.of(price));

        BigDecimal cost = calculator.calculate("ANTHROPIC", "claude-haiku-5-5", 60, 432);

        // Same numbers as the first real call in the execution log
        assertThat(cost).isEqualByComparingTo("0.000222");
    }

    @Test
    void highestCostUsesTheWholePromptAndTheLongestAnswer() {
        ModelPrice price = mock(ModelPrice.class);
        when(price.getInputPer1k()).thenReturn(new BigDecimal("0.0001"));
        when(price.getOutputPer1k()).thenReturn(new BigDecimal("0.0005"));
        givenPrice(Optional.of(price));
        UseCaseSetup setup = new UseCaseSetup("ANTHROPIC", "claude-haiku-5-5", 1500, 1, "0123456789", "", null, null);

        // 10 + 90 characters in, 1,500 tokens out
        assertThat(calculator.calculateHighest(setup, "x".repeat(90))).isEqualByComparingTo("0.000760");
    }

    @Test
    void returnsNullWhenThePriceIsUnknown() {
        givenPrice(Optional.empty());

        assertThat(calculator.calculate("ANTHROPIC", "claude-haiku-5-5", 60, 432)).isNull();
    }

    private void givenPrice(Optional<ModelPrice> price) {
        when(prices.findFirstByProviderAndModelAndValidFromLessThanEqualOrderByValidFromDesc(
                eq("ANTHROPIC"), eq("claude-haiku-5-5"), any(Instant.class))).thenReturn(price);
    }
}
