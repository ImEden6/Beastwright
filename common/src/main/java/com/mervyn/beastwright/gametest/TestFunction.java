package com.mervyn.beastwright.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Rotation;

import java.util.function.Consumer;

record TestFunction(String batchName, String testName, String structureName, Rotation rotation, int maxTicks, int setupTicks, boolean required,
                    boolean manualOnly, int maxAttempts, int requiredSuccesses, boolean skyAccess, Consumer<GameTestHelper> function) {

    TestFunction(String batchName, String testName, String structureName, int maxTicks, int setupTicks, boolean required, Consumer<GameTestHelper> function) {
        this(batchName, testName, structureName, Rotation.NONE, maxTicks, setupTicks, required, function);
    }

    TestFunction(String batchName, String testName, String structureName, Rotation rotation, int maxTicks, int setupTicks, boolean required, Consumer<GameTestHelper> function) {
        this(batchName, testName, structureName, rotation, maxTicks, setupTicks, required, false, 1, 1, false, function);
    }
}
