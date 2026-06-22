package com.localbridge.hl7gen.engine;

import com.localbridge.hl7gen.generator.PersonGenerator;
import com.localbridge.hl7gen.model.Provider;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Fixed pool of providers representing the clinical staff at a facility.
 * Generated once at TestRun initialization and reused across all scenarios.
 */
public class ProviderPool {

    private final List<Provider> providers;
    private final Map<String, List<Provider>> byRole      = new HashMap<>();
    private final Map<String, List<Provider>> bySpecialty = new HashMap<>();

    public ProviderPool(List<Provider> providers) {
        this.providers = Collections.unmodifiableList(providers);
        providers.forEach(p -> {
            byRole.computeIfAbsent(p.getRoleCode(), k -> new ArrayList<>()).add(p);
            bySpecialty.computeIfAbsent(p.getSpecialty(), k -> new ArrayList<>()).add(p);
        });
    }

    public static ProviderPool build(PersonGenerator gen, int count) {
        List<Provider> pool = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            pool.add(gen.generateProvider("provider_" + String.format("%04d", i),
                null, null, null, null, "AT", 28, 70));
        }
        return new ProviderPool(pool);
    }

    public Provider pick(Random rng) {
        return providers.get(rng.nextInt(providers.size()));
    }

    public Provider pick(Random rng, String role, List<Provider> exclude) {
        List<Provider> candidates = byRole.getOrDefault(role, providers);
        if (exclude != null && !exclude.isEmpty()) {
            Set<String> excNpis = exclude.stream()
                .map(Provider::getNpi).collect(Collectors.toSet());
            List<Provider> filtered = candidates.stream()
                .filter(p -> !excNpis.contains(p.getNpi())).collect(Collectors.toList());
            if (!filtered.isEmpty()) candidates = filtered;
        }
        return candidates.get(rng.nextInt(candidates.size()));
    }

    public Map<String, Provider> pickTeam(Random rng, List<String> roles) {
        Map<String, Provider> team = new LinkedHashMap<>();
        List<Provider> assigned   = new ArrayList<>();
        for (String role : roles) {
            Provider p = pick(rng, role, assigned);
            team.put(role, p);
            assigned.add(p);
        }
        return team;
    }

    public List<Provider> getProviders() { return providers; }
    public int size()                    { return providers.size(); }
}
