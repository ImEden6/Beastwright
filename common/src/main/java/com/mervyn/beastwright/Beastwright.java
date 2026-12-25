package com.mervyn.beastwright;

import com.mervyn.beastwright.platform.Services;
import com.mervyn.beastwright.registry.BWBlockEntities;
import com.mervyn.beastwright.registry.BWBlocks;
import com.mervyn.beastwright.registry.BWCreativeTabs;
import com.mervyn.beastwright.registry.BWEntities;
import com.mervyn.beastwright.registry.BWItems;
import com.mervyn.beastwright.registry.BWMaps;
import com.mervyn.beastwright.registry.BWProcessors;
import com.mervyn.beastwright.registry.BWSounds;
import com.mervyn.beastwright.registry.BWStructures;

public class Beastwright {

    public static void init() {
        Constants.LOG.info("Initializing {} on {}", Constants.MOD_NAME, Services.PLATFORM.getPlatformName());
        BWConfig.init();
        BWBlocks.init();
        BWBlockEntities.init();
        BWEntities.init();
        BWItems.init();
        BWSounds.init();
        BWProcessors.init();
        BWStructures.init();
        BWMaps.init();
        BWCreativeTabs.init();
    }
}
