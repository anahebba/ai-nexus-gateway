package com.ainexus.nexusgateway.dto;

import com.ainexus.nexusgateway.provider.AiResponse;

/** An answer, and which provider and model we asked for it. */
public record AiAnswer(AiResponse response, String provider, String model, boolean fromBackup) {}
