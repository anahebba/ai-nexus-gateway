package com.ainexus.nexusgateway.execution;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "model_price")
public class ModelPrice {
    @Id private UUID id;
    private String provider;
    private String model;
    @Column(name = "input_per_1k")  private BigDecimal inputPer1k;
    @Column(name = "output_per_1k") private BigDecimal outputPer1k;
    private Instant validFrom;

    protected ModelPrice() {}

    public BigDecimal getInputPer1k() { return inputPer1k; }
    public BigDecimal getOutputPer1k() { return outputPer1k; }
}