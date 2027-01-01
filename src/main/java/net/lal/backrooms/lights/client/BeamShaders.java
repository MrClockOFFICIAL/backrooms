package net.lal.backrooms.lights.client;

import java.util.LinkedHashMap;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Teaches the game's own world shaders about light you carry. The lights ride along at the end of the fog's uniform block (every world
 * shader reads it, and menus use an empty one, so nothing on a menu is ever lit), and each shader gets a few lines added as it is
 * loaded. Nothing of the game's is copied: the lines are put in next to ones that are already there. If a resource pack has changed a
 * shader so that they no longer fit, none are added and {@link BeamLights} falls back to unseen light blocks.
 */
public final class BeamShaders {
    private BeamShaders() {}

    /** The most lights drawn at once (the nearest ones win). */
    public static final int MAX = 8;
    /** Where our part of the fog block starts (its own 40 bytes, rounded up to 16), and how big the whole block is. */
    public static final int OFFSET = 48, SIZE = OFFSET + 16 + MAX * 48;

    private static volatile boolean fits;

    /** Whether the shaders were loaded with our lines in. */
    public static boolean fits() { return fits; }

    private record Swap(String find, String put) {}

    private static final String FOG = "    float FogCloudsEnd;\n", INCLUDE = "#include <minecraft:fog.glsl>\n";

    private static final String BLOCK = """
                vec4 BkCount;
                vec4 BkPlace[8];
                vec4 BkAim[8];
                vec4 BkGlow[8];
            """;

    /** place: xyz from the camera, w reach. aim: xyz the way it points, w half its width in radians (0: shines all round). glow: rgb, w how far before something's in the way. */
    private static final String LIGHT = """

            vec4 bk_light(vec4 lit, vec4 bare, vec3 pos, float near) {
                int n = int(BkCount.x);
                if (n == 0) return lit;
                vec3 face = cross(dFdx(pos), dFdy(pos));
                float len = length(face);
                face = len > 0.0 ? face / len : vec3(0.0, 1.0, 0.0);
                if (dot(face, pos) > 0.0) face = -face;
                vec3 sum = vec3(0.0);
                for (int i = 0; i < n; i++) {
                    vec3 to = pos - BkPlace[i].xyz;
                    float d = length(to), reach = BkPlace[i].w;
                    if (d >= reach) continue;
                    to /= max(d, 0.001);
                    float turned = dot(face, -to);
                    float edge = 1.0 - (d / reach) * (d / reach);
                    float s = smoothstep(-0.02, 0.12, turned) * (0.45 + 0.55 * max(turned, 0.0)) * edge;
                    if (BkAim[i].w > 0.0) {
                        float t = acos(clamp(dot(to, BkAim[i].xyz), -1.0, 1.0)) / BkAim[i].w;
                        if (t >= 2.4) continue;
                        float hot = 1.0 - smoothstep(0.05, 0.46, t);
                        float ring = smoothstep(0.62, 0.78, t) * (1.0 - smoothstep(0.78, 0.94, t));
                        s *= (2.3 * hot + 0.85 * (1.0 - smoothstep(0.35, 1.0, t)) + 0.12 * ring + 0.07 * (1.0 - smoothstep(0.6, 2.4, t))) / (1.0 + d * d * 0.0045);
                        s *= 1.0 - smoothstep(BkGlow[i].w, BkGlow[i].w + 1.5, d);
                    } else {
                        s *= 1.6 * edge / (1.0 + d * d * 0.05);
                    }
                    sum += BkGlow[i].rgb * s;
                }
                if (near > 0.0) sum *= smoothstep(near, near + 0.4, length(pos));
                return vec4(lit.rgb + max(bare.rgb - lit.rgb, vec3(0.0)) * (1.0 - exp(-sum * 1.8)), lit.a);
            }

            """;

    private static final Map<String, Swap[]> EDITS = new LinkedHashMap<>();

    private static void shader(String name, int at, String out, String outPut, String set, String setPut, String use, String usePut, boolean bare) {
        String o = "layout(location = " + at + ") %s vec3 bkPos;\n" + (bare ? "layout(location = " + (at + 1) + ") %s vec4 bkBare;\n" : "");
        EDITS.put("shaders/core/" + name + ".vsh", new Swap[]{new Swap(out, outPut + (bare ? o.formatted("out", "out") : o.formatted("out"))), new Swap(set, setPut)});
        EDITS.put("shaders/core/" + name + ".fsh", new Swap[]{new Swap(INCLUDE, INCLUDE + LIGHT + (bare ? o.formatted("in", "in") : o.formatted("in"))), new Swap(use, usePut)});
    }

    static {
        EDITS.put("shaders/include/fog.glsl", new Swap[]{new Swap(FOG, FOG + BLOCK)});
        String main = "void main() {\n", uv = "    texCoord0 = UV0;\n";
        shader("terrain", 5, main, "", uv, uv + "    bkPos = pos;\n    bkBare = Color;\n",
                " * vertexColor;", " * bk_light(vertexColor, bkBare, bkPos, 0.0);", true);
        shader("block", 4, main, "", uv, uv + "    bkPos = pos;\n    bkBare = Color;\n",
                " * vertexColor * ColorModulator;", " * bk_light(vertexColor, bkBare, bkPos, 0.9) * ColorModulator;", true);
        shader("particle", 4, main, "", uv, uv + "    bkPos = Position;\n    bkBare = Color;\n",
                " * vertexColor * ColorModulator;", " * bk_light(vertexColor, bkBare, bkPos, 0.9) * ColorModulator;", true);
        for (String s : new String[]{"entity", "item"})
            shader(s, 8, main, "", uv, uv + "    bkPos = Position;\n", "color *= lightMapColor;", "color *= bk_light(lightMapColor, vec4(1.0), bkPos, 0.9);", false);
        // the new outputs go just before main(), so main() itself has to be put back after them
        EDITS.replaceAll((k, v) -> k.endsWith(".vsh") ? new Swap[]{new Swap(main, v[0].put + "\n" + main), v[1]} : v);
    }

    /** Looks at every shader we'd change before any is loaded: all of them fit, or none are touched. */
    public static void check(ResourceManager files) {
        boolean ok = true;
        for (var e : EDITS.entrySet()) {
            String text = null;
            try {
                var r = files.getResource(Identifier.withDefaultNamespace(e.getKey()));
                if (r.isPresent()) text = r.get().readAllAsString().replace("\r\n", "\n");
            } catch (java.io.IOException x) { text = null; }
            for (Swap s : e.getValue()) if (text == null || !text.contains(s.find)) {
                BackroomsMod.LOGGER.warn("Carried lights: {} isn't the game's own ({}), so they'll use light blocks", e.getKey(), s.find.strip());
                ok = false;
                break;
            }
        }
        fits = ok;
    }

    /** The shader's text with our lines in it, if it's one we change. */
    public static String edit(Identifier file, String text) {
        if (!fits || !file.getNamespace().equals("minecraft")) return text;
        Swap[] swaps = EDITS.get(file.getPath());
        if (swaps == null) return text;
        String t = text.replace("\r\n", "\n");
        for (Swap s : swaps) {
            int i = t.indexOf(s.find);
            if (i >= 0) t = t.substring(0, i) + s.put + t.substring(i + s.find.length());
        }
        return t;
    }
}
