package com.mervyn.beastwright.worldgen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LairCavernTest {

    @Test
    void arenaFloorIsAlwaysClear() {
        int[][] arenas = {{64, 40, 64}, {40, 24, 40}, {28, 16, 28}, {32, 16, 48}, {36, 28, 36}};
        for (int[] a : arenas) {
            for (long seed = 0; seed < 40; seed++) {
                LairCavern cavern = LairCavern.around(a[0], a[1], a[2], seed * 7919L);
                for (int dx = -a[0] / 2; dx < a[0] - a[0] / 2; dx++) {
                    for (int dz = -a[2] / 2; dz < a[2] - a[2] / 2; dz++) {
                        assertTrue(cavern.inside(dx, dz), "arena " + a[0] + "x" + a[2] + " column " + dx + "," + dz + " is outside the cavern");
                        assertEquals(0, cavern.floor(dx, dz), "arena column " + dx + "," + dz + " sits on talus");
                        assertTrue(cavern.ceiling(dx, dz) >= a[1], "arena column " + dx + "," + dz + " ceiling " + cavern.ceiling(dx, dz) + " < " + a[1]);
                    }
                }
            }
        }
    }

    @Test
    void wallsCloseOffAtTheRim() {
        LairCavern cavern = LairCavern.around(40, 24, 40, 5L);
        assertTrue(!cavern.inside(cavern.radiusX() * 2, 0));
        assertTrue(cavern.ceiling(cavern.radiusX() * 2, 0) <= 1);
    }

    @Test
    void templateClearsTheCeiling() {
        int span = 40;
        int margin = 6;
        LairCavern cavern = LairCavern.around(40, span + margin, 40, 5L);
        int templateTop = span - 1;
        int floor = LairCavern.floorFor(0);
        for (int dx = -20; dx < 20; dx++) {
            for (int dz = -20; dz < 20; dz++) {
                assertTrue(floor + cavern.ceiling(dx, dz) > templateTop, "ceiling clips template at " + dx + "," + dz);
            }
        }
    }

    @Test
    void steepDomeSidesAreSealed() {
        LairCavern cavern = LairCavern.around(64, 40, 64, 5L);
        for (int dx = -cavern.radiusX(); dx <= cavern.radiusX(); dx++) {
            for (int dz = -cavern.radiusZ(); dz <= cavern.radiusZ(); dz++) {
                if (!cavern.inside(dx, dz)) {
                    continue;
                }
                int open = cavern.ceiling(dx, dz);
                for (int[] side : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int x = dx + side[0];
                    int z = dz + side[1];
                    if (cavern.inside(x, z)) {
                        assertTrue(cavern.shellTop(x, z) >= open, "column " + x + "," + z + " leaves the side of " + dx + "," + dz + " open");
                    }
                }
            }
        }
    }
}
