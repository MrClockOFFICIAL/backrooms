package net.lal.backrooms.stilllife.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.stilllife.StillLifeConfig;
import net.lal.backrooms.stilllife.StillNet;
import net.lal.backrooms.stilllife.StillSkin;
import net.lal.backrooms.stilllife.StillSkins;
import net.lal.backrooms.stilllife.StillTraits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

/**
 * Skins, on the client: found (in the mod, from the server, or the one this client already has for a player), turned into a Still Life
 * once for each skin, seed and set of scars, and let go again when nobody has looked at it for a while.
 */
public final class StillTextures {
    private StillTextures() {}

    private static final class Made {
        Identifier id;
        TextureResources tex;
        long used;
    }

    private static final Map<String, StillSkin> SKINS = new HashMap<>();
    private static final Map<String, Long> ASKED = new HashMap<>();
    private static final Map<String, Made> MADE = new HashMap<>();
    private static int next;
    /** Test hook: how many textures are being kept. */
    public static int kept() { return MADE.size(); }

    public static void clear() {
        for (Made m : MADE.values()) drop(m);
        MADE.clear();
        ASKED.clear();
        SKINS.keySet().removeIf(k -> !k.startsWith(StillSkins.SHIP));
    }

    /** From the server: a skin only it has. Nothing in it means it has no such skin (any more). */
    public static void got(StillNet.SkinData d) {
        StillSkin s = null;
        if (d.png().length > 0) s = decode(d.png(), d.mode());
        SKINS.put(d.id(), s == null ? spare(d.id()) : s);
    }

    /** The skin itself, or null if it isn't here yet. */
    public static StillSkin skin(String id) {
        StillSkin s = SKINS.get(id);
        if (s != null) return s;
        Minecraft mc = Minecraft.getInstance();
        if (id.startsWith(StillSkins.SHIP)) s = shipped(id);
        else if (id.startsWith(StillSkins.LOCAL)) {
            long now = System.currentTimeMillis();
            if (mc.getConnection() != null && now - ASKED.getOrDefault(id, 0L) > 5000 && ClientPlayNetworking.canSend(StillNet.SkinAsk.TYPE)) {
                ASKED.put(id, now);
                ClientPlayNetworking.send(new StillNet.SkinAsk(id));
            }
            return null;
        } else if (id.startsWith(StillSkins.PLAYER)) s = player(mc, id);
        if (s == null) s = spare(id);
        SKINS.put(id, s);
        return s;
    }

    private static StillSkin decode(byte[] png, int mode) {
        if (!StillSkins.isSkin(png)) return null;
        try (NativeImage img = NativeImage.read(png)) {
            int w = img.getWidth(), h = img.getHeight();
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = img.getPixel(x, y);
            return new StillSkin(px, false, mode);
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("A skin could not be read: {}", e.toString());
            return null;
        }
    }

    private static StillSkin shipped(String id) {
        Identifier at = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "still_life/skins/" + id.substring(StillSkins.SHIP.length()) + ".png");
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(at)) {
            return decode(in.readAllBytes(), StillSkins.mode(id));
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("No skin {}: {}", at, e.toString());
            return null;
        }
    }

    private static StillSkin spare(String id) {
        return shipped(StillSkins.SHIP + StillSkins.SHIPPED.get(Math.floorMod(id.hashCode(), StillSkins.SHIPPED.size())).name());
    }

    /** The skin this client already has for somebody. */
    private static StillSkin player(Minecraft mc, String id) {
        try {
            UUID u = UUID.fromString(id.substring(StillSkins.PLAYER.length()).split("/")[0]);
            if (mc.getConnection() == null || mc.getConnection().getPlayerInfo(u) == null) return null;
            var skin = mc.getConnection().getPlayerInfo(u).getSkin();
            int mode = skin.model() == PlayerModelType.SLIM ? 2 : 1;
            Identifier at = skin.body().texturePath();
            if (skin.body() instanceof ClientAsset.DownloadedTexture) {
                String hash = at.getPath().substring(at.getPath().lastIndexOf('/') + 1);
                Path file = skinFolder().resolve(hash.length() > 2 ? hash.substring(0, 2) : "xx").resolve(hash);
                return Files.exists(file) ? decode(Files.readAllBytes(file), mode) : null;
            }
            try (InputStream in = mc.getResourceManager().open(at)) {
                return decode(in.readAllBytes(), mode);
            }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("No skin for {}: {}", id, e.toString());
            return null;
        }
    }

    /** Where the game keeps the skins it has downloaded. */
    static Path skinFolder() {
        return ASSETS.resolve("skins");
    }

    private static final Path ASSETS = assets();

    private static Path assets() {
        String[] a = net.fabricmc.loader.api.FabricLoader.getInstance().getLaunchArguments(false);
        for (int i = 0; i + 1 < a.length; i++) if (a[i].equals("--assetsDir")) return Path.of(a[i + 1]);
        return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("assets");
    }

    /** A Still Life's own texture, or null while its skin is on its way. */
    public static Identifier of(String skin, long seed, String scars, StillTraits t, boolean dead) {
        String key = (dead ? "dead|" : "") + skin + "|" + seed + "|" + scars;
        Made m = MADE.get(key);
        if (m == null) {
            StillSkin s = skin(skin);
            if (s == null) return null;
            int[] px = seed == 0 ? s.whole() : dead ? s.bare(t, StillLifeConfig.get().puttyShift) : s.convert(t, StillLifeConfig.get().puttyShift);
            for (String c : scars.split(";")) {
                String[] q = c.split(",");
                if (q.length == 4) StillSkin.scar(px, Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]) / 100.0, Integer.parseInt(q[3]));
            }
            m = upload(px, StillSkin.W * StillSkin.K, StillSkin.H * StillSkin.K);
            MADE.put(key, m);
        }
        m.used = System.currentTimeMillis();
        return m.id;
    }

    /** What was worn above the waist, cut to fit arms three or four pixels wide. */
    public static Identifier worn(String skin, boolean slim) {
        String key = skin + (slim ? "|worn slim" : "|worn");
        Made m = MADE.get(key);
        if (m == null) {
            StillSkin s = skin(skin);
            if (s == null) return null;
            m = upload(s.clothes(slim), 64, 64);
            MADE.put(key, m);
        }
        m.used = System.currentTimeMillis();
        return m.id;
    }

    private static Made upload(int[] px, int w, int h) {
        Made m = new Made();
        m.id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "still_life/" + next++);
        try (NativeImage img = new NativeImage(w, h, false)) {
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
            m.tex = TextureResources.from2dImage(m.id::toString, img);
        }
        Minecraft.getInstance().getTextureManager().registerProvider(m.id, new ExternalTextureProvider(m.tex));
        return m;
    }

    private static void drop(Made m) {
        Minecraft.getInstance().getTextureManager().release(m.id);
        m.tex.close();
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        MADE.values().removeIf(m -> {
            if (now - m.used < 60_000) return false;
            drop(m);
            return true;
        });
    }
}
