package com.mervyn.beastwright;

import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWProcessors;

public class Beastwright {

    public static void init() {
        Constants.LOG.info("Initializing {} on {}", Constants.MOD_NAME, Services.PLATFORM.getPlatformName());
        BWBlocks.init();
        BWProcessors.init();
    }
}
