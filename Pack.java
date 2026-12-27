package kit;

import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;

/** Builds a resource pack from your colour and sound choices. */
final class Pack {
    static final List<String> TEXTURES = new ArrayList<>();
    static {
        String[] materials = {"wooden", "stone", "iron", "golden", "diamond", "netherite"};
        for (String m : materials) for (String t : new String[]{"sword", "axe", "pickaxe", "shovel"}) TEXTURES.add("item/" + m + "_" + t);
        for (String m : new String[]{"leather", "chainmail", "iron", "golden", "diamond", "netherite"})
            for (String a : new String[]{"helmet", "chestplate", "leggings", "boots"}) TEXTURES.add("item/" + m + "_" + a);
        for (String s : ("mace trident bow bow_pulling_0 bow_pulling_1 bow_pulling_2 crossbow_standby crossbow_pulling_0 "
            + "crossbow_pulling_1 crossbow_pulling_2 crossbow_arrow crossbow_firework arrow spectral_arrow tipped_arrow_base "
            + "tipped_arrow_head totem_of_undying ender_pearl end_crystal golden_apple golden_carrot cooked_beef "
            + "experience_bottle potion splash_potion lingering_potion potion_overlay wind_charge elytra turtle_helmet "
            + "firework_rocket water_bucket lava_bucket powder_snow_bucket fishing_rod snowball egg flint_and_steel "
            + "chorus_fruit tnt_minecart").split(" ")) TEXTURES.add("item/" + s);
        for (String s : ("respawn_anchor_top respawn_anchor_top_off respawn_anchor_bottom respawn_anchor_side0 "
            + "respawn_anchor_side1 respawn_anchor_side2 respawn_anchor_side3 respawn_anchor_side4 glowstone obsidian "
            + "crying_obsidian cobweb tnt_side tnt_top tnt_bottom").split(" ")) TEXTURES.add("block/" + s);
        for (String s : ("end_crystal/end_crystal end_crystal/end_crystal_beam trident shield_base shield_base_nopattern").split(" "))
            TEXTURES.add("entity/" + s);
        for (String m : new String[]{"leather", "chainmail", "iron", "gold", "diamond", "netherite"}) {
            TEXTURES.add("entity/equipment/humanoid/" + m);
            TEXTURES.add("entity/equipment/humanoid_leggings/" + m);
        }
        TEXTURES.add("entity/equipment/humanoid/turtle_scute");
        TEXTURES.add("entity/equipment/wings/elytra");
    }

    static void apply() {
        Minecraft mc = Minecraft.getInstance();
        try {
            Path root = mc.getResourcePackDirectory().resolve("DonutKit");
            Path assets = root.resolve("assets/minecraft");
            if (Files.exists(root)) try (var walk = Files.walk(root)) {
                for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
            Files.createDirectories(assets);
            Files.writeString(root.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":46,\"description\":\"Donut PvP Kit\"}}");
            for (var e : Kit.config.colors.entrySet()) tint(mc, assets, "textures/" + e.getKey() + ".png", e.getValue());
            Map<String, Object> sounds = new LinkedHashMap<>();
            Kit.config.sounds.forEach((from, to) -> sounds.put(from, Map.of("replace", true,
                "sounds", List.of(Map.of("name", "minecraft:" + to, "type", "event")))));
            Files.writeString(assets.resolve("sounds.json"), new GsonBuilder().create().toJson(sounds));
            enable("file/DonutKit");
        } catch (Exception e) { e.printStackTrace(); }
    }

    static void tint(Minecraft mc, Path assets, String path, int color) throws Exception {
        var source = mc.getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, ResourceLocation.withDefaultNamespace(path));
        if (source == null) return;
        BufferedImage in;
        try (InputStream s = source.get()) { in = ImageIO.read(s); }
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < in.getWidth(); x++) for (int y = 0; y < in.getHeight(); y++) {
            int p = in.getRGB(x, y);
            float light = (0.3f * (p >> 16 & 255) + 0.59f * (p >> 8 & 255) + 0.11f * (p & 255)) / 255f * 1.3f + 0.1f;
            int r = Math.min(255, (int) ((color >> 16 & 255) * light));
            int g = Math.min(255, (int) ((color >> 8 & 255) * light));
            int b = Math.min(255, (int) ((color & 255) * light));
            out.setRGB(x, y, p & 0xFF000000 | r << 16 | g << 8 | b);
        }
        Path file = assets.resolve(path);
        Files.createDirectories(file.getParent());
        ImageIO.write(out, "png", file.toFile());
        var meta = mc.getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, ResourceLocation.withDefaultNamespace(path + ".mcmeta"));
        if (meta != null) try (InputStream s = meta.get()) { Files.copy(s, assets.resolve(path + ".mcmeta")); }
    }

    /** Turns a pack on, puts it on top and reloads. */
    static void enable(String id) {
        Minecraft mc = Minecraft.getInstance();
        var repo = mc.getResourcePackRepository();
        repo.reload();
        repo.removePack(id);
        repo.addPack(id);
        mc.options.resourcePacks.remove(id);
        mc.options.resourcePacks.add(id);
        mc.options.save();
        mc.reloadResourcePacks();
    }
}
