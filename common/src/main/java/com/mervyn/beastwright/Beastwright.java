package com.mervyn.beastwright;

import com.mervyn.beastwright.platform.Services;

public class Beastwright {

    public static void init() {
        Constants.LOG.info("Initializing {} on {}", Constants.MOD_NAME, Services.PLATFORM.getPlatformName());
    }
}
