package com.mervyn.beastwright.client;

import com.mervyn.beastwright.Constants;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.client.display.MarkerOverlay;
import journeymap.api.v2.client.model.MapImage;
import journeymap.api.v2.common.JourneyMapPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@JourneyMapPlugin(apiVersion = IClientAPI.API_VERSION)
public class JourneyMapMarks implements IClientPlugin {

    private static final int ICON_SIZE = 8;
    private static final int DISPLAY_SIZE = 2 * ICON_SIZE;

    private final Map<LairMarks.Mark, MarkerOverlay> shown = new HashMap<>();
    private IClientAPI journeyMap;

    @Override
    public String getModId() {
        return Constants.MOD_ID;
    }

    @Override
    public void initialize(IClientAPI api) {
        journeyMap = api;
        LairMarks.showOn(this::update);
    }

    private void update(Set<LairMarks.Mark> carried) {
        shown.entrySet().removeIf(entry -> {
            if (carried.contains(entry.getKey())) {
                return false;
            }
            journeyMap.remove(entry.getValue());
            return true;
        });
        for (LairMarks.Mark mark : carried) {
            MarkerOverlay marker = shown.computeIfAbsent(mark, JourneyMapMarks::marker);
            if (!journeyMap.exists(marker)) {
                try {
                    journeyMap.show(marker);
                } catch (Exception e) {
                    Constants.LOG.warn("JourneyMap didn't take the mark for {}", mark.name(), e);
                }
            }
        }
    }

    private static MarkerOverlay marker(LairMarks.Mark mark) {
        MapImage icon = new MapImage(mark.icon(), 0, 0, ICON_SIZE, ICON_SIZE, 0xFFFFFF, 1.0f)
                .setDisplayWidth(DISPLAY_SIZE)
                .setDisplayHeight(DISPLAY_SIZE)
                .centerAnchors();
        MarkerOverlay marker = new MarkerOverlay(Constants.MOD_ID, mark.pos(), icon);
        marker.setDimension(mark.dimension()).setTitle(mark.name());
        return marker;
    }
}
