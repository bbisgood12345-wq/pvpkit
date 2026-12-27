package kit;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class Kit implements ClientModInitializer {
    static final class Config {
        Set<String> mods = new HashSet<>();
        Map<String, Integer> colors = new TreeMap<>();
        Map<String, String> sounds = new TreeMap<>();
    }
    static Config config = new Config();
    static double earned;
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donutpvpkit.json");
    static final Pattern PAY = Pattern.compile("^\\.?\\w{2,17} paid you \\$ ?([\\d,]+(?:\\.\\d+)?)([KMBT]?)\\.?$", Pattern.CASE_INSENSITIVE);

    static void save() {
        try { Files.writeString(FILE, new Gson().toJson(config)); } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void onInitializeClient() {
        try { if (Files.exists(FILE)) config = new Gson().fromJson(Files.readString(FILE), Config.class); }
        catch (Exception e) { e.printStackTrace(); }

        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping("Open PvP Kit",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Donut PvP Kit"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) mc.setScreen(new Menu());
        });
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            Matcher m = PAY.matcher(msg.getString().replaceAll("§.", "").trim());
            if (overlay || !m.matches()) return;
            double mult = switch (m.group(2).toUpperCase()) { case "K" -> 1e3; case "M" -> 1e6; case "B" -> 1e9; case "T" -> 1e12; default -> 1; };
            earned += Double.parseDouble(m.group(1).replace(",", "")) * mult;
        });
        HudRenderCallback.EVENT.register((g, delta) -> Hud.draw(g, Minecraft.getInstance()));
    }
}
