package com.ainexus.nexusgateway.dto;

import java.util.List;

/** One person on the people page. The password hash never leaves the server. */
public record ConsolePerson(String email, String role, boolean active, List<String> apps) {}
