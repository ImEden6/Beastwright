package com.mervyn.beastwright.worldgen;

public record LairCavern(int radiusX, int radiusZ, int height, long seed) {

    public static final int SHELL = 4;
    public static final int FOUNDATION = 3;
    public static final int BURIED_LAYERS = 1;
    static final double WOBBLE = 0.06;
    static final double ARENA_EDGE = 0.9;
    static final double TALUS_START = 0.93;
    static final int WALL_CELL = 18;
    static final long TALUS_SALT = 3;
    static final int TALUS_CELL = 4;
    static final long DOME_SALT = 0x5DEECE66DL;
    static final int DOME_CELL = 9;
    static final double SQUARENESS = 4.0;

    // a superellipse with exponent 4 puts the arena's corners at 2^(1/4) of the half width, so pad the
    // radius by that, then by the wall wobble, so the whole arena floor stays under ARENA_EDGE
    public static LairCavern around(int arenaX, int arenaY, int arenaZ, long seed) {
        double pad = Math.pow(2.0, 0.25) / (ARENA_EDGE * (1.0 - WOBBLE));
        int rx = (int) Math.ceil(arenaX / 2.0 * pad) + 1;
        int rz = (int) Math.ceil(arenaZ / 2.0 * pad) + 1;
        return new LairCavern(rx, rz, arenaY, seed);
    }

    public static int floorFor(int templateMinY) {
        return templateMinY + BURIED_LAYERS;
    }

    public double depth(int dx, int dz) {
        double nx = Math.abs(dx) / (double) radiusX;
        double nz = Math.abs(dz) / (double) radiusZ;
        double r = Math.pow(Math.pow(nx, SQUARENESS) + Math.pow(nz, SQUARENESS), 1.0 / SQUARENESS);
        return r / (1.0 + WOBBLE * noise(seed, dx, dz, WALL_CELL));
    }

    public boolean inside(int dx, int dz) {
        return depth(dx, dz) < 1.0;
    }

    public int floor(int dx, int dz) {
        double t = depth(dx, dz);
        if (t <= TALUS_START) {
            return 0;
        }
        double s = Math.min(1.0, (t - TALUS_START) / (1.0 - TALUS_START));
        double rough = 0.5 + 0.5 * noise(seed + TALUS_SALT, dx, dz, TALUS_CELL);
        return (int) Math.round(s * s * (3 - 2 * s) * (3 + 2 * rough));
    }

    public int ceiling(int dx, int dz) {
        double t = Math.min(1.0, depth(dx, dz));
        double bumps = 1.5 * (1.0 + noise(seed ^ DOME_SALT, dx, dz, DOME_CELL));
        if (t <= ARENA_EDGE) {
            double u = t / ARENA_EDGE;
            return (int) Math.floor(height + crown() * (1.0 - u * u) + bumps);
        }
        double u = (t - ARENA_EDGE) / (1.0 - ARENA_EDGE);
        return (int) Math.floor((height + bumps) * Math.sqrt(Math.max(0.0, 1.0 - u * u)));
    }

    public int shellTop(int dx, int dz) {
        return depth(dx, dz) <= ARENA_EDGE ? ceiling(dx, dz) + SHELL : top();
    }

    public int crown() {
        return Math.max(4, height / 4);
    }

    public int top() {
        return height + crown() + 3;
    }

    public int extent() {
        return (int) Math.ceil(Math.max(radiusX, radiusZ) * (1.0 + WOBBLE)) + SHELL;
    }

    public double outsideDistance(int dx, int dz) {
        return (depth(dx, dz) - 1.0) * Math.min(radiusX, radiusZ);
    }

    static double noise(long seed, int x, int z, int cell) {
        int cx = Math.floorDiv(x, cell);
        int cz = Math.floorDiv(z, cell);
        double fx = smooth((x - cx * (double) cell) / cell);
        double fz = smooth((z - cz * (double) cell) / cell);
        double a = lattice(seed, cx, cz);
        double b = lattice(seed, cx + 1, cz);
        double c = lattice(seed, cx, cz + 1);
        double d = lattice(seed, cx + 1, cz + 1);
        double top = a + (b - a) * fx;
        double bottom = c + (d - c) * fx;
        return top + (bottom - top) * fz;
    }

    private static double lattice(long seed, int x, int z) {
        return (mix(seed, x, z) >>> 11) * 0x1.0p-53 * 2.0 - 1.0;
    }

    private static long mix(long seed, int x, int z) {
        long h = seed + x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }
}
