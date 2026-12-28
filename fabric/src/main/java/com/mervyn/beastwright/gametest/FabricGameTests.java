package com.mervyn.beastwright.gametest;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;

import java.util.stream.Stream;

public class FabricGameTests {

    // The fabric-gametest entrypoint only looks for annotated methods, so ours register from here
    public FabricGameTests() {
        DynamicRegistrySetupCallback.EVENT.register(registries -> registries.getOptional(Registries.TEST_INSTANCE).ifPresent(instances -> {
            Registry<TestEnvironmentDefinition<?>> environments = registries.getOptional(Registries.TEST_ENVIRONMENT).orElseThrow();
            TestRegistry.register(Stream.of(TestRegistry.gates(), TestRegistry.everythingElse()).flatMap(tests -> tests.stream()).toList(),
                    (id, environment) -> Registry.registerForHolder(environments, id, environment),
                    (id, test) -> Registry.register(instances, id, test));
        }));
        ServerLifecycleEvents.SERVER_STARTED.register(TestRegistry::raiseGround);
    }
}
