package com.mervyn.beastwright.gametest;

import net.minecraft.gametest.framework.TestFunction;

import java.util.Collection;
import java.util.regex.Pattern;

final class PickedTests {

    private static final Pattern NAMES = Pattern.compile(System.getenv().getOrDefault("BEASTWRIGHT_TESTS", ""));

    private PickedTests() {
    }

    static Collection<TestFunction> of(Collection<TestFunction> tests) {
        return tests.stream().filter(test -> NAMES.matcher(test.getTestName()).find()).toList();
    }
}
