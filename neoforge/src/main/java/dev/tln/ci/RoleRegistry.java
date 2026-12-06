package dev.tln.ci;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class RoleRegistry {
    public record Role(String id, String name, String tactic, String main, String off, String armor, String profile, int weight) {
        boolean heavyGuard() { return tactic.equals("guard") && armor.equals("heavy") && off.equals("shield"); }
    }
    public record Species(String id, String leader, boolean water, boolean neutral, List<Role> roles) {
        public Optional<Role> role(String id) { return roles.stream().filter(r -> r.id().equals(id)).findFirst(); }
        public Optional<Role> choose(int roll, boolean baby) {
            if (roll < 0 || roll >= 100) throw new IllegalArgumentException("roll");
            for (Role r : roles) {
                roll -= r.weight();
                if (roll < 0) return baby && r.id().equals(leader) ? Optional.empty() : Optional.of(r);
            }
            return Optional.empty();
        }
        public List<String> slots() { return roles.stream().map(Role::id).filter(r -> !r.equals(leader)).toList(); }
        public Map<String, String> seats() {
            Map<String, String> seats = new LinkedHashMap<>();
            for (Role role : roles) {
                if (role.id().equals(leader)) continue;
                seats.put(role.id(), role.id());
                if (role.heavyGuard())
                    seats.put(role.id() + "#2", role.id());
            }
            return Collections.unmodifiableMap(seats);
        }
    }
    private final Map<String, Species> species;
    private final Map<String, Integer> biomeTiers;
    private RoleRegistry(Map<String, Species> species, Map<String, Integer> biomeTiers) {
        this.species = Map.copyOf(species); this.biomeTiers = Map.copyOf(biomeTiers);
    }
    public static RoleRegistry load() {
        try (var in = RoleRegistry.class.getResourceAsStream("/tln_combat_ci/roles.json")) {
            if (in == null) throw new IllegalStateException("Missing roles.json");
            var root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, Species> species = new LinkedHashMap<>();
            for (var entry : root.getAsJsonObject("roles").entrySet()) {
                var data = entry.getValue().getAsJsonObject();
                var roles = data.getAsJsonArray("roles");
                var weights = data.getAsJsonArray("weights");
                if (roles.size() != weights.size()) throw new IllegalArgumentException("Weight count: " + entry.getKey());
                List<Role> values = new ArrayList<>();
                Set<String> ids = new HashSet<>();
                int total = 0;
                for (int i = 0; i < roles.size(); i++) {
                    var r = roles.get(i).getAsJsonObject();
                    String id = r.get("id").getAsString();
                    int w = weights.get(i).getAsInt();
                    if (!ids.add(id) || w < 0 || w > 100) throw new IllegalArgumentException("Invalid role: " + id);
                    total += w;
                    values.add(new Role(id, r.get("name").getAsString(), r.get("tactic").getAsString(), r.get("main").getAsString(), r.get("off").getAsString(), r.get("armor").getAsString(), r.get("profile").getAsString(), w));
                }
                String leader = data.get("leader").isJsonNull() ? "" : data.get("leader").getAsString();
                if (total > 100 || (!leader.isEmpty() && !ids.contains(leader))) throw new IllegalArgumentException("Invalid species " + entry.getKey());
                species.put(entry.getKey(), new Species(entry.getKey(), leader, data.get("water").getAsBoolean(), data.get("neutral").getAsBoolean(), List.copyOf(values)));
            }
            for (var x : root.getAsJsonArray("excluded")) if (species.containsKey(x.getAsString())) throw new IllegalArgumentException("Excluded species in registry");
            Map<String,Integer> biomes = new HashMap<>();
            for (var x : root.getAsJsonObject("biomeTiers").entrySet()) {
                int tier=x.getValue().getAsInt(); if(tier<1||tier>5)throw new IllegalArgumentException("Invalid biome tier"); biomes.put(x.getKey(),tier);
            }
            return new RoleRegistry(species,biomes);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    public Optional<Species> species(String id) { return Optional.ofNullable(species.get(id)); }
    public Collection<Species> allSpecies(){return species.values();}
    public int speciesCount() { return species.size(); }
    public int roleCount() { return species.values().stream().mapToInt(s -> s.roles().size()).sum(); }
    public int biomeTier(String id) { return biomeTiers.getOrDefault(id,1); }
}
