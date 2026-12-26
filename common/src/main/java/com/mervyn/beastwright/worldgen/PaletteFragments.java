package com.mervyn.beastwright.worldgen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mervyn.beastwright.Constants;
import com.mervyn.beastwright.platform.Services;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public class PaletteFragments extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new GsonBuilder().create();
    public static final String FOLDER = "beastwright/palette";
    public static final PaletteFragments INSTANCE = new PaletteFragments();

    public record Entry(ResourceLocation id, boolean tag, int weight) {
    }

    public record Fragment(ResourceLocation id, List<String> requiredMods, int priority, Map<ResourceLocation, List<Entry>> rules) {
    }

    public record Pool(List<List<Block>> targets, int[] weights, int total) {

        public Block pick(RandomSource random) {
            List<Block> target = target(random);
            return target.size() == 1 ? target.get(0) : target.get(random.nextInt(target.size()));
        }

        private List<Block> target(RandomSource random) {
            if (targets.size() == 1) {
                return targets.get(0);
            }
            int roll = random.nextInt(total);
            for (int i = 0; i < targets.size(); i++) {
                roll -= weights[i];
                if (roll < 0) {
                    return targets.get(i);
                }
            }
            return targets.get(targets.size() - 1);
        }

        public List<Block> blocks() {
            return targets.stream().flatMap(List::stream).toList();
        }
    }

    private final Map<String, List<Fragment>> byTheme = new HashMap<>();
    private final Map<String, Map<Block, Pool>> resolved = new ConcurrentHashMap<>();

    public PaletteFragments() {
        super(GSON, FOLDER);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, List<Fragment>> loaded = new HashMap<>();
        for (var entry : objects.entrySet()) {
            ResourceLocation id = entry.getKey();
            int slash = id.getPath().indexOf('/');
            if (slash <= 0 || !entry.getValue().isJsonObject()) {
                Constants.LOG.warn("palette fragment {} isn't under a theme folder, skipping", id);
                continue;
            }
            try {
                loaded.computeIfAbsent(id.getPath().substring(0, slash), t -> new ArrayList<>())
                        .add(parse(id, entry.getValue().getAsJsonObject()));
            } catch (Exception e) {
                Constants.LOG.warn("Failed to parse palette fragment {}: {}", id, e.getMessage());
            }
        }
        synchronized (byTheme) {
            byTheme.clear();
            byTheme.putAll(loaded);
        }
        tagsChanged();
        Constants.LOG.info("Loaded palette fragments for {} themes", loaded.size());
    }

    public void tagsChanged() {
        synchronized (byTheme) {
            resolved.clear();
        }
    }

    public static Fragment parse(ResourceLocation id, JsonObject obj) {
        List<String> mods = new ArrayList<>();
        if (obj.has("required_mods")) {
            obj.getAsJsonArray("required_mods").forEach(e -> mods.add(e.getAsString()));
        }
        int priority = obj.has("priority") ? obj.get("priority").getAsInt() : 0;
        Map<ResourceLocation, List<Entry>> rules = new LinkedHashMap<>();
        for (JsonElement el : obj.getAsJsonArray("rules")) {
            JsonObject rule = el.getAsJsonObject();
            List<Entry> to = new ArrayList<>();
            for (JsonElement t : rule.getAsJsonArray("to")) {
                JsonObject target = t.getAsJsonObject();
                int weight = target.has("weight") ? target.get("weight").getAsInt() : 1;
                boolean tag = target.has("tag");
                to.add(new Entry(new ResourceLocation(target.get(tag ? "tag" : "block").getAsString()), tag, Math.max(1, weight)));
            }
            rules.putIfAbsent(new ResourceLocation(rule.get("from").getAsString()), List.copyOf(to));
        }
        return new Fragment(id, List.copyOf(mods), priority, rules);
    }

    public static Map<ResourceLocation, List<Entry>> merge(List<Fragment> fragments, Predicate<String> modLoaded, Predicate<Entry> exists) {
        List<Fragment> live = fragments.stream()
                .filter(f -> f.requiredMods().stream().allMatch(modLoaded))
                .sorted(Comparator.comparingInt(Fragment::priority).reversed().thenComparing(f -> f.id().toString()))
                .toList();
        Map<ResourceLocation, List<Entry>> merged = new LinkedHashMap<>();
        for (Fragment fragment : live) {
            for (var rule : fragment.rules().entrySet()) {
                if (merged.containsKey(rule.getKey())) {
                    continue;
                }
                List<Entry> present = rule.getValue().stream().filter(exists).toList();
                if (!present.isEmpty()) {
                    merged.put(rule.getKey(), present);
                }
            }
        }
        return merged;
    }

    @Nullable
    public Pool pool(String theme, Block standIn) {
        Map<Block, Pool> pools = resolved.get(theme);
        if (pools == null) {
            synchronized (byTheme) {
                pools = resolved.computeIfAbsent(theme, this::resolve);
            }
        }
        return pools.get(standIn);
    }

    private Map<Block, Pool> resolve(String theme) {
        Map<ResourceLocation, List<Entry>> merged = merge(byTheme.getOrDefault(theme, List.of()),
                Services.PLATFORM::isModLoaded, entry -> !blocks(entry).isEmpty());
        Map<Block, Pool> pools = new HashMap<>();
        for (var rule : merged.entrySet()) {
            if (!BuiltInRegistries.BLOCK.containsKey(rule.getKey())) {
                continue;
            }
            List<List<Block>> targets = rule.getValue().stream().map(PaletteFragments::blocks).toList();
            int[] weights = rule.getValue().stream().mapToInt(Entry::weight).toArray();
            int total = 0;
            for (int w : weights) {
                total += w;
            }
            pools.put(BuiltInRegistries.BLOCK.get(rule.getKey()), new Pool(targets, weights, total));
        }
        return pools;
    }

    private static List<Block> blocks(Entry entry) {
        if (entry.tag()) {
            return BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, entry.id()))
                    .map(tag -> tag.stream().map(Holder::value).toList()).orElse(List.of());
        }
        return BuiltInRegistries.BLOCK.getOptional(entry.id()).stream().toList();
    }
}
