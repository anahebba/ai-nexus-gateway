package com.ainexus.nexusgateway.provider.anthropic;

/** One message to Claude. role says who is speaking, for example user. */
public record Message(String role, String content) {}
