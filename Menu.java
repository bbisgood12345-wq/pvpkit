package kit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import java.util.*;

final class Menu extends Screen {
    static final String[] TABS = {"Mods", "Colors", "Sounds", "Packs"};
    static final String[] COLOR_NAMES = {"Default", "Red", "Orange", "Yellow", "Lime", "Green", "Cyan", "Blue", "Purple", "Pink", "White", "Black"};
    static final int[] COLORS = {-1, 0xFF2222, 0xFF8800, 0xFFEE22, 0x66FF33, 0x118833, 0x22EEFF, 0x2255FF, 0x9933FF, 0xFF55BB, 0xFFFFFF, 0x333333};
    static int tab;

    private final List<AbstractWidget> rows = new ArrayList<>();
    private List<Modrinth.Result> results = new ArrayList<>();
    private String query = "", status = "", soundTarget;
    private int page;

    Menu() { super(Component.literal("Donut PvP Kit")); }

    private Button button(String label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        rows.clear();
        int left = width / 2 - 155;
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            button((tab == i ? "§e" : "") + TABS[i], left + i * 78, 8, 76, () -> { tab = t; page = 0; query = ""; soundTarget = null; status = ""; rebuildWidgets(); });
        }
        if (tab != 0) {
            EditBox box = new EditBox(font, left, 34, tab == 3 ? 230 : 310, 18, Component.literal("Search"));
            box.setValue(query);
            box.setResponder(s -> { query = s; page = 0; if (tab != 3) list(); });
            addRenderableWidget(box);
            if (tab == 3) button("Search", left + 235, 33, 75, this::search);
        }
        button("<", left, height - 26, 30, () -> { if (page > 0) page--; list(); });
        button(">", left + 34, height - 26, 30, () -> { page++; list(); });
        if (tab == 1 || tab == 2) button("Apply", left + 150, height - 26, 75, () -> { Kit.save(); Pack.apply(); });
        if (tab == 1) button("Reset all", left + 70, height - 26, 76, () -> { Kit.config.colors.clear(); list(); });
        if (tab == 2) button("Reset all", left + 70, height - 26, 76, () -> { Kit.config.sounds.clear(); soundTarget = null; list(); });
        button("Done", left + 235, height - 26, 75, this::onClose);
        list();
    }

    private void search() {
        status = "Searching...";
        Modrinth.search(query).whenComplete((r, e) -> minecraft.execute(() -> {
            status = e != null ? "Search failed" : r.isEmpty() ? "No packs found" : "Click a pack to add it";
            if (e == null) { results = r; page = 0; if (minecraft.screen == this) list(); }
        }));
    }

    private static String pretty(String path) { return path.replace("entity/equipment/", "worn ").replace('/', ' ').replace('_', ' '); }

    private void list() {
        rows.forEach(this::removeWidget);
        rows.clear();
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT).trim().replace(' ', '_');
        if (tab == 0) {
            for (String mod : Hud.MODS) {
                labels.add(mod + (Kit.config.mods.contains(mod) ? ": §aON" : ": §cOFF"));
                actions.add(() -> { if (!Kit.config.mods.remove(mod)) Kit.config.mods.add(mod); Kit.save(); list(); });
            }
        } else if (tab == 1) {
            for (String tex : Pack.TEXTURES) {
                if (!tex.contains(q)) continue;
                int current = Kit.config.colors.getOrDefault(tex, -1), found = 0;
                for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == current) found = i;
                int next = (found + 1) % COLORS.length;
                labels.add(pretty(tex) + ": " + COLOR_NAMES[found]);
                actions.add(() -> {
                    if (next == 0) Kit.config.colors.remove(tex); else Kit.config.colors.put(tex, COLORS[next]);
                    list();
                });
            }
        } else if (tab == 2) {
            status = soundTarget == null ? "1. Pick the sound to change" : "2. New sound for " + soundTarget;
            for (ResourceLocation id : BuiltInRegistries.SOUND_EVENT.keySet().stream().sorted().toList()) {
                String path = id.getPath();
                if (!id.getNamespace().equals("minecraft") || !path.contains(q)) continue;
                String changed = soundTarget == null && Kit.config.sounds.containsKey(path) ? " §a-> " + Kit.config.sounds.get(path) : "";
                labels.add(path + changed);
                actions.add(() -> pickSound(path));
            }
        } else {
            for (Modrinth.Result r : results) {
                labels.add(r.title());
                actions.add(() -> {
                    status = "Adding " + r.title() + "...";
                    Modrinth.add(r).whenComplete((v, e) -> minecraft.execute(() -> status = e == null ? "Added " + r.title() : "Could not add that pack"));
                });
            }
        }
        int perPage = Math.max(1, (height - 100) / 22);
        page = Math.min(page, Math.max(0, (labels.size() - 1) / perPage));
        for (int i = page * perPage; i < Math.min(labels.size(), (page + 1) * perPage); i++) {
            rows.add(button(labels.get(i), width / 2 - 155, 68 + (i % perPage) * 22, 310, actions.get(i)));
        }
    }

    private void pickSound(String path) {
        if (soundTarget == null) {
            soundTarget = path;
            query = "";
        } else {
            // no chains or loops: a replaced sound can't also be a replacement
            var map = Kit.config.sounds;
            if (path.equals(soundTarget)) map.remove(path);
            else if (map.containsKey(path) || map.containsValue(soundTarget)) { status = "That would loop, pick another"; return; }
            else map.put(soundTarget, path);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                SoundEvent.createVariableRangeEvent(ResourceLocation.withDefaultNamespace(path)), 1f, 1f));
            soundTarget = null;
            query = "";
        }
        page = 0;
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, status, width / 2, 56, 0xFFFFFFFF);
    }

    @Override
    public void onClose() { Kit.save(); super.onClose(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
