package com.mervyn.beastwright.gametest;

import com.mervyn.beastwright.Constants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.stream.Stream;

final class TestRegistry {

    private static final int RAISED_GROUND = 2;

    private TestRegistry() {
    }

    static Collection<TestFunction> gates() {
        return GateGameTests.tests();
    }

    static Collection<TestFunction> everythingElse() {
        return Stream.of(LairGameTests.tests(), TameGameTests.tests(), HitboxGameTests.tests(), HouseGameTests.tests(), WalkInGameTests.tests(),
                TravelGameTests.tests(), PaletteGameTests.tests()).flatMap(Collection::stream).toList();
    }

    static void register(Collection<TestFunction> tests, BiFunction<Identifier, TestEnvironmentDefinition<?>, Holder<TestEnvironmentDefinition<?>>> environments,
                         BiConsumer<Identifier, GameTestInstance> instances) {
        Map<String, Holder<TestEnvironmentDefinition<?>>> batches = new HashMap<>();
        for (TestFunction test : tests) {
            Holder<TestEnvironmentDefinition<?>> batch = batches.computeIfAbsent(test.batchName(),
                    name -> environments.apply(Identifier.fromNamespaceAndPath(Constants.MOD_ID, name), new TestEnvironmentDefinition.SetGameRules(rules())));
            Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, test.testName().substring(Constants.MOD_ID.length() + 1));
            instances.accept(id, new Instance(id, test, batch));
        }
    }

    // The test server used to turn these off by itself
    private static GameRuleMap rules() {
        GameRuleMap rules = GameRuleMap.of();
        rules.set(GameRules.SPAWN_MOBS, false);
        rules.set(GameRules.ADVANCE_WEATHER, false);
        rules.set(GameRules.RANDOM_TICK_SPEED, 0);
        rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0);
        return rules;
    }

    // Structures are placed one block higher than on 1.21.1, and the empty bottom layer in ours that keeps the old test coordinates adds another
    static void raiseGround(MinecraftServer server) {
        if (server instanceof GameTestServer && server.overworld().getChunkSource().getGenerator() instanceof FlatLevelSource flat) {
            flat.settings().getLayersInfo().add(1, new FlatLayerInfo(RAISED_GROUND, Blocks.DIRT));
            flat.settings().updateLayers();
        }
    }

    private static class Instance extends FunctionGameTestInstance {

        private final Consumer<GameTestHelper> function;

        Instance(Identifier id, TestFunction test, Holder<TestEnvironmentDefinition<?>> batch) {
            super(ResourceKey.create(Registries.TEST_FUNCTION, id), new TestData<>(batch, Identifier.parse(test.structureName()), test.maxTicks(), test.setupTicks(),
                    test.required(), test.rotation(), test.manualOnly(), test.maxAttempts(), test.requiredSuccesses(), test.skyAccess(), 0));
            this.function = test.function();
        }

        @Override
        public void run(GameTestHelper helper) {
            function.accept(helper);
        }
    }
}
