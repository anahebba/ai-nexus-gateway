package com.ainexus.nexusgateway.provider.anthropic;


/** One piece of Claude's answer. type is text, thinking or another kind. */
public record ContentBlock(String type, String text) {}
