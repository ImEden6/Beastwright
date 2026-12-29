package com.mervyn.beastwright;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PixelSizeTest {

    private static final Path ENTITIES = Path.of("../assets/beastwright");
    private static final Path BLOCKS = Path.of("src/main/resources/assets/beastwright");
    private static final Path SCALES = Path.of("src/main/resources/beastwright.boss_scales.json");
    private static final int PIXELS_PER_BLOCK = 16;
    private static final int UNITS_PER_BLOCK = 16;
    private static final double SLOP = 0.02;
    private static final int MOST_PER_UNIT = 4;
    private static final int UV_SPAN = 16;
    private static final String OURS = "beastwright:";
    private static final float GAP = 0.06f;
    private static final float EDGE = 0.02f;
    private static final float ROUNDING = 0.001f;
    private static final Set<String> MIXED_BLOCKS = Set.of(
            "house_map_table", "house_spyglass", "house_wheel_still", "house_wheel_walk", "house_wheel_wander", "reward_vault", "reward_vault_open"
    );

    private record Face(String name, double[] size, double[] pixels, double[] shown, boolean buried) {

        boolean fits(int perUnit) {
            return buried || matches(perUnit, new double[]{1, 1}) || matches(perUnit, shown);
        }

        private boolean matches(int perUnit, double[] scale) {
            for (int i = 0; i < 2; i++) {
                double want = size[i] * scale[i] * perUnit;
                if (Math.abs(pixels[i] - want) > SLOP) {
                    return false;
                }
            }
            return true;
        }
    }

    @Test
    void everyEntityModelHasOnePixelSize() throws IOException {
        List<String> wrong = new ArrayList<>();
        JsonObject scales = read(SCALES);
        List<Path> models = jsons(ENTITIES.resolve("geo/entity"));
        assertTrue(models.size() > 1, "no entity models found");
        for (Path path : models) {
            String id = path.getFileName().toString().replace(".geo.json", "");
            check(id, entityFaces(id, read(path)), perUnit(id, scales), wrong);
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void everyBlockModelHasOnePixelSize() throws IOException {
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (Path path : jsons(BLOCKS.resolve("models/block"))) {
            String id = path.getFileName().toString().replace(".json", "");
            JsonObject model = read(path);
            if (!model.has("elements") || MIXED_BLOCKS.contains(id)) {
                continue;
            }
            List<Face> faces = blockFaces(model);
            check(id, faces, bestFit(faces), wrong);
            checked++;
        }
        assertTrue(checked > 0, "no block models found");
        assertEquals(List.of(), wrong);
    }

    private static int perUnit(String id, JsonObject scales) {
        String boss = id.replaceFirst("_stage\\d$", "");
        if (!scales.has(boss)) {
            return PIXELS_PER_BLOCK / UNITS_PER_BLOCK;
        }
        JsonObject entry = scales.getAsJsonObject(boss);
        int pixels = entry.has("pixels_per_block") ? entry.get("pixels_per_block").getAsInt() : PIXELS_PER_BLOCK;
        return Math.max(1, (int) Math.round(pixels * entry.get("scale").getAsDouble() / UNITS_PER_BLOCK));
    }

    private static int bestFit(List<Face> faces) {
        return IntStream.rangeClosed(1, MOST_PER_UNIT).boxed()
                .min(Comparator.comparingLong(size -> faces.stream().filter(face -> !face.fits(size)).count()))
                .orElseThrow();
    }

    private static void check(String id, List<Face> faces, int perUnit, List<String> wrong) {
        assertTrue(!faces.isEmpty(), id + " has no faces");
        for (Face face : faces) {
            if (face.fits(perUnit)) {
                continue;
            }
            wrong.add("%s: %s is %sx%s pixels on %sx%s".formatted(id, face.name, face.pixels[0], face.pixels[1], face.size[0], face.size[1]));
        }
    }

    private static List<Face> entityFaces(String id, JsonObject geo) throws IOException {
        Map<String, double[]> shown = biggestScales(ENTITIES.resolve("animations/entity/" + id + ".animation.json"));
        List<Face> faces = new ArrayList<>();
        for (JsonElement entry : geo.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            JsonObject bone = entry.getAsJsonObject();
            if (!bone.has("cubes")) {
                continue;
            }
            String name = bone.get("name").getAsString();
            double[] scale = shown.getOrDefault(name, new double[]{1, 1, 1});
            JsonArray cubes = bone.getAsJsonArray("cubes");
            for (JsonElement element : cubes) {
                JsonObject cube = element.getAsJsonObject();
                double[] size = numbers(cube.getAsJsonArray("size"));
                for (var side : cube.getAsJsonObject("uv").entrySet()) {
                    double[] pixels = numbers(side.getValue().getAsJsonObject().getAsJsonArray("uv_size"));
                    boolean buried = Math.abs(pixels[0]) == 1 && Math.abs(pixels[1]) == 1 && buried(cube, side.getKey(), cubes);
                    add(faces, name + " " + side.getKey(), side.getKey(), size, pixels, scale, buried);
                }
            }
        }
        return faces;
    }

    private static List<Face> blockFaces(JsonObject model) throws IOException {
        List<Face> faces = new ArrayList<>();
        Map<String, String> textures = textures(model);
        int index = 0;
        for (JsonElement entry : model.getAsJsonArray("elements")) {
            JsonObject element = entry.getAsJsonObject();
            double[] from = numbers(element.getAsJsonArray("from"));
            double[] to = numbers(element.getAsJsonArray("to"));
            double[] size = {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
            for (var side : element.getAsJsonObject("faces").entrySet()) {
                JsonObject face = side.getValue().getAsJsonObject();
                if (!face.has("uv")) {
                    continue;
                }
                double[] uv = numbers(face.getAsJsonArray("uv"));
                double[] sheet = sheetSize(textures, face.get("texture").getAsString());
                double[] pixels = {(uv[2] - uv[0]) * sheet[0] / UV_SPAN, (uv[3] - uv[1]) * sheet[1] / UV_SPAN};
                if (face.has("rotation") && face.get("rotation").getAsInt() % 180 != 0) {
                    pixels = new double[]{pixels[1], pixels[0]};
                }
                add(faces, "element " + index + " " + side.getKey(), side.getKey(), size, pixels, new double[]{1, 1, 1}, false);
            }
            index++;
        }
        return faces;
    }

    private static Map<String, String> textures(JsonObject model) throws IOException {
        Map<String, String> textures = new HashMap<>();
        if (model.has("parent") && model.get("parent").getAsString().startsWith(OURS)) {
            textures.putAll(textures(read(BLOCKS.resolve("models/" + model.get("parent").getAsString().substring(OURS.length()) + ".json"))));
        }
        if (model.has("textures")) {
            model.getAsJsonObject("textures").asMap().forEach((key, value) -> textures.put(key, value.getAsString()));
        }
        return textures;
    }

    private static double[] sheetSize(Map<String, String> textures, String texture) throws IOException {
        while (texture.startsWith("#")) {
            String key = texture;
            texture = textures.get(key.substring(1));
            assertNotNull(texture, "no texture for " + key);
        }
        if (!texture.startsWith(OURS)) {
            return new double[]{UV_SPAN, UV_SPAN};
        }
        BufferedImage image = ImageIO.read(BLOCKS.resolve("textures/" + texture.substring(OURS.length()) + ".png").toFile());
        return new double[]{image.getWidth(), image.getHeight()};
    }

    private static void add(List<Face> faces, String name, String side, double[] size, double[] pixels, double[] scale, boolean buried) {
        int across = side.equals("east") || side.equals("west") ? 2 : 0;
        int down = side.equals("up") || side.equals("down") ? 2 : 1;
        if (size[across] != 0 && size[down] != 0) {
            faces.add(new Face(name, new double[]{Math.abs(size[across]), Math.abs(size[down])},
                    new double[]{Math.abs(pixels[0]), Math.abs(pixels[1])}, new double[]{scale[across], scale[down]}, buried));
        }
    }

    private static boolean buried(JsonObject cube, String side, JsonArray cubes) {
        float[] size = floats(cube, "size");
        int axis = side.equals("east") || side.equals("west") ? 0 : side.equals("up") || side.equals("down") ? 1 : 2;
        int across = axis == 0 ? 1 : 0;
        int down = axis == 2 ? 1 : 2;
        boolean far = side.equals("west") || side.equals("up") || side.equals("south");
        int columns = samples(size[across]);
        int rows = samples(size[down]);
        Vector3f origin = vector(cube, "origin");
        Vector3f pivot = vector(cube, "pivot");
        for (int i = 0; i < columns * rows; i++) {
            float[] at = new float[3];
            at[axis] = far ? size[axis] + GAP : -GAP;
            at[across] = size[across] * Mth.lerp((float) (i % columns) / (columns - 1), EDGE, 1 - EDGE);
            at[down] = size[down] * Mth.lerp((float) (i / columns) / (rows - 1), EDGE, 1 - EDGE);
            Vector3f point = new Vector3f(at).add(origin).sub(pivot);
            if (!covered(turn(cube).transform(point).add(pivot), cube, cubes)) {
                return false;
            }
        }
        return true;
    }

    private static int samples(float length) {
        return Math.max(5, (int) (length / 3) + 1);
    }

    private static boolean covered(Vector3f point, JsonObject cube, JsonArray cubes) {
        for (JsonElement element : cubes) {
            JsonObject other = element.getAsJsonObject();
            if (other == cube) {
                continue;
            }
            Vector3f pivot = vector(other, "pivot");
            Vector3f inside = turn(other).transpose().transform(point.sub(pivot, new Vector3f())).add(pivot).sub(vector(other, "origin"));
            Vector3f size = vector(other, "size");
            if (inside.x >= -ROUNDING && inside.y >= -ROUNDING && inside.z >= -ROUNDING
                    && inside.x <= size.x + ROUNDING && inside.y <= size.y + ROUNDING && inside.z <= size.z + ROUNDING) {
                return true;
            }
        }
        return false;
    }

    private static Matrix3f turn(JsonObject cube) {
        Vector3f degrees = vector(cube, "rotation");
        return new Matrix3f().rotateZ((float) Math.toRadians(-degrees.z)).rotateY((float) Math.toRadians(degrees.y)).rotateX((float) Math.toRadians(-degrees.x));
    }

    private static Vector3f vector(JsonObject cube, String key) {
        return new Vector3f(floats(cube, key));
    }

    private static float[] floats(JsonObject cube, String key) {
        if (!cube.has(key)) {
            return new float[3];
        }
        double[] v = numbers(cube.getAsJsonArray(key));
        return new float[]{(float) v[0], (float) v[1], (float) v[2]};
    }

    private static Map<String, double[]> biggestScales(Path path) throws IOException {
        Map<String, double[]> biggest = new HashMap<>();
        if (!Files.exists(path)) {
            return biggest;
        }
        for (JsonElement animation : read(path).getAsJsonObject("animations").asMap().values()) {
            if (!animation.getAsJsonObject().has("bones")) {
                continue;
            }
            for (var bone : animation.getAsJsonObject().getAsJsonObject("bones").entrySet()) {
                JsonElement scale = bone.getValue().getAsJsonObject().get("scale");
                if (scale != null && scale.isJsonObject()) {
                    double[] most = biggest.computeIfAbsent(bone.getKey(), key -> new double[]{1, 1, 1});
                    scale.getAsJsonObject().asMap().values().forEach(key -> grow(most, key));
                }
            }
        }
        return biggest;
    }

    private static void grow(double[] most, JsonElement key) {
        JsonElement value = key.isJsonObject() ? key.getAsJsonObject().get("vector") : key;
        if (value == null || !value.isJsonArray()) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            JsonElement axis = value.getAsJsonArray().get(i);
            if (axis.getAsJsonPrimitive().isNumber()) {
                most[i] = Math.max(most[i], axis.getAsDouble());
            }
        }
    }

    private static double[] numbers(JsonArray array) {
        return array.asList().stream().mapToDouble(JsonElement::getAsDouble).toArray();
    }

    private static List<Path> jsons(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static JsonObject read(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
