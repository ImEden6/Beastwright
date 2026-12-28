package com.mervyn.beastwright.client.fx;

import com.google.gson.JsonParser;
import com.mervyn.beastwright.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

public class BedrockParticleLoader extends SimplePreparableReloadListener<Map<Identifier, BedrockParticleDef>> {

    public static final BedrockParticleLoader INSTANCE = new BedrockParticleLoader();
    private Map<Identifier, BedrockParticleDef> defs = Map.of();

    @Override
    protected Map<Identifier, BedrockParticleDef> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<Identifier, BedrockParticleDef> out = new HashMap<>();
        var resources = manager.listResources("bedrock_particles", p -> p.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            Identifier file = entry.getKey();
            String path = file.getPath();
            String name = path.substring("bedrock_particles/".length(), path.length() - ".json".length());
            Identifier id = Identifier.fromNamespaceAndPath(file.getNamespace(), name);
            try (Reader reader = entry.getValue().openAsReader()) {
                out.put(id, BedrockParticleDef.parse(id, JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception e) {
                Constants.LOG.warn("Failed to parse bedrock particle {}: {}", id, e.getMessage());
            }
        }
        return out;
    }

    @Override
    protected void apply(Map<Identifier, BedrockParticleDef> prepared, ResourceManager manager, ProfilerFiller profiler) {
        defs = Map.copyOf(prepared);
    }

    @Nullable
    public BedrockParticleDef get(Identifier id) {
        return defs.get(id);
    }

    public int count() {
        return defs.size();
    }
}
