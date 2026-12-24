package com.ainexus.nexusgateway.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** The price of one model from a certain date. Prices are per 1,000 tokens. */
@Entity
@Table(name = "model_price")
public class ModelPrice {
    @Id private UUID id;
    private String provider;
    private String model;
    // BigDecimal keeps exact decimals, which matters for money
    @Column(name = "input_per_1k")  private BigDecimal inputPer1k;
    @Column(name = "output_per_1k") private BigDecimal outputPer1k;
    // The newest price whose date has passed is used
    private Instant validFrom;

    protected ModelPrice() {}

    public BigDecimal getInputPer1k() { return inputPer1k; }
    public BigDecimal getOutputPer1k() { return outputPer1k; }
}
