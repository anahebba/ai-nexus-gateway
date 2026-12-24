package com.ainexus.nexusgateway.provider;

/** Why the AI stopped writing: it finished, it hit the token limit, or something else. */
public enum StopReason { COMPLETED, MAX_TOKENS, OTHER }
