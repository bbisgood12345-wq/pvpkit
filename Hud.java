package kit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

final class Hud {
    static final String[] MODS = {"Armor durability", "Totem counter", "Crystal counter", "Anchor + glowstone counter",
        "Pearl + gapple counter", "Potion timers", "Coordinates", "Direction", "FPS", "Ping", "Keystrokes",
        "Money earned (session)", "Clock"};

    static boolean on(int i) { return Kit.config.mods.contains(MODS[i]); }

    static void draw(GuiGraphics g, Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.options.hideGui) return;
        var inv = p.getInventory();
        int[] y = {4};
        if (on(1)) line(g, mc, y, "Totems: " + inv.countItem(Items.TOTEM_OF_UNDYING));
        if (on(2)) line(g, mc, y, "Crystals: " + inv.countItem(Items.END_CRYSTAL));
        if (on(3)) line(g, mc, y, "Anchors: " + inv.countItem(Items.RESPAWN_ANCHOR) + "  Glowstone: " + inv.countItem(Items.GLOWSTONE));
        if (on(4)) line(g, mc, y, "Pearls: " + inv.countItem(Items.ENDER_PEARL) + "  Gapples: " + inv.countItem(Items.GOLDEN_APPLE));
        if (on(5)) for (MobEffectInstance e : p.getActiveEffects()) {
            int s = e.getDuration() / 20;
            line(g, mc, y, e.getEffect().value().getDisplayName().getString() + " " + (e.isInfiniteDuration() ? "∞" : s / 60 + ":" + String.format("%02d", s % 60)));
        }
        if (on(6)) line(g, mc, y, "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
        if (on(7)) line(g, mc, y, "Facing: " + p.getDirection().getName());
        if (on(8)) line(g, mc, y, "FPS: " + mc.getFps());
        if (on(9)) {
            var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
            if (info != null) line(g, mc, y, "Ping: " + info.getLatency() + " ms");
        }
        if (on(10)) {
            long w = mc.getWindow().getWindow();
            line(g, mc, y, key("W", mc.options.keyUp.isDown()) + key("A", mc.options.keyLeft.isDown())
                + key("S", mc.options.keyDown.isDown()) + key("D", mc.options.keyRight.isDown())
                + key("LMB", GLFW.glfwGetMouseButton(w, 0) == 1) + key("RMB", GLFW.glfwGetMouseButton(w, 1) == 1));
        }
        if (on(11)) line(g, mc, y, "Earned: $" + String.format("%,.0f", Kit.earned));
        if (on(12)) line(g, mc, y, LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a")));
        if (on(0)) {
            int x = g.guiWidth() / 2 + 100, row = g.guiHeight() - 20;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = p.getItemBySlot(slot);
                if (!s.isEmpty()) {
                    g.renderItem(s, x, row);
                    g.renderItemDecorations(mc.font, s, x, row);
                    x += 20;
                }
            }
        }
    }

    static String key(String name, boolean down) { return down ? "§a[" + name + "]§r " : "§7[" + name + "]§r "; }

    static void line(GuiGraphics g, Minecraft mc, int[] y, String s) {
        g.drawString(mc.font, s, 4, y[0], 0xFFFFFFFF, true);
        y[0] += 10;
    }
}
