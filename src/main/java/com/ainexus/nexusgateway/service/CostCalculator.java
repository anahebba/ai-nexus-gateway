package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.repository.ModelPriceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** Works out the cost of a call: the highest possible cost before it, and the real cost after it. */
@Component
public class CostCalculator {

    private final ModelPriceRepository prices;

    public CostCalculator(ModelPriceRepository prices) {
        this.prices = prices;
    }

    /** Before the call: a high guess. We count every character as one token, and expect the longest answer. */
    public BigDecimal calculateHighest(UseCaseSetup setup, String userPrompt) {
        int systemLength = setup.systemPrompt() == null ? 0 : setup.systemPrompt().length();
        return calculate(setup.provider(), setup.model(),
                systemLength + userPrompt.length(), setup.maxTokens());
    }

    /** Returns null when no price is known. Unknown is not the same as free. */
    public BigDecimal calculate(String provider, String model, int inputTokens, int outputTokens) {
        return prices.findFirstByProviderAndModelAndValidFromLessThanEqualOrderByValidFromDesc(
                        provider, model, Instant.now())
                .map(p -> p.getInputPer1k().multiply(BigDecimal.valueOf(inputTokens))
                        .add(p.getOutputPer1k().multiply(BigDecimal.valueOf(outputTokens)))
                        // prices are per 1,000 tokens, so divide by 1,000
                        .movePointLeft(3)
                        .setScale(6, RoundingMode.HALF_UP))
                .orElse(null);
    }
}
