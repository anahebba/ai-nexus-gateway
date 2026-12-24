package com.ainexus.nexusgateway.provider;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Step 5 of every call starts here: finds the right adapter by its name.
 * A new provider needs a new adapter class. Nothing in this file changes.
 */
@Component
public class ProviderRegistry {

    private final Map<String, ProviderAdapter> adapters;

    public ProviderRegistry(List<ProviderAdapter> adapters) {
        this.adapters = adapters.stream()
                .collect(Collectors.toMap(ProviderAdapter::name, Function.identity()));
    }

    public ProviderAdapter get(String name) {
        ProviderAdapter adapter = adapters.get(name);
        if (adapter == null) {
            // The database has a name we do not know, so say which names are possible
            throw new IllegalArgumentException(
                    "Unknown provider '" + name + "'. Available: " + adapters.keySet());
        }
        return adapter;
    }
}
