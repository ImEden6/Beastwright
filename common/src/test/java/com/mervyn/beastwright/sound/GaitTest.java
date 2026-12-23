package com.mervyn.beastwright.sound;

import com.mervyn.beastwright.entity.Gait;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GaitTest {

    @Test
    void everyFootfallSoundsOncePerLoop() {
        Gait gait = new Gait(() -> null, 32, 8, 16, 24, 31);
        for (double frame : new double[]{0.13, 0.33, 0.9, 1.7}) {
            int steps = 0;
            double last = 0.0;
            for (double at = frame; at < 32 * 50; at += frame) {
                double now = at % 32;
                if (gait.landed(last, now)) {
                    steps++;
                }
                last = now;
            }
            assertEquals(4 * 50, steps, "frame of " + frame + " ticks");
        }
    }
}
