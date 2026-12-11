package gros;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class Menu extends Screen {
    // ---------- дані ----------
    private static class Slider {
        final String name, key;
        final float min, max, def;
        Slider(String name, String key, float min, float max, float def) {
            this.name = name; this.key = key; this.min = min; this.max = max; this.def = def;
        }
        float get() { return Config.f(key, def); }
        void set(float v) { Config.setF(key, v); }
    }

    private static class Module {
        final String name, desc;
        final int category;
        final BooleanSupplier on;
        final Runnable toggle;
        final Slider[] sliders;
        float anim = -1;
        Module(int category, String name, String desc, BooleanSupplier on, Runnable toggle, Slider... sliders) {
            this.category = category; this.name = name; this.desc = desc; this.on = on; this.toggle = toggle; this.sliders = sliders;
        }
    }

    private static final String[] CATS = {"All", "Visual", "Effects", "Combat", "HUD", "Utilities"};
    private static final String[] PAGES = {"Configs", "Friends", "Waypoints"};
    private static int page = 0; // 0-5 категорії, 6-8 сторінки налаштувань

    private final List<Module> modules = List.of(
        new Module(1, "Fullbright", "Max brightness", () -> Gros.bright, Gros::toggleBright),
        new Module(1, "ViewModel", "Move hands and items", () -> Gros.viewmodel, () -> Gros.viewmodel = !Gros.viewmodel,
            new Slider("X", "vmX", -1f, 1f, 0.1f), new Slider("Y", "vmY", -1f, 1f, -0.05f), new Slider("Z", "vmZ", -1.5f, 0.5f, -0.2f)),
        new Module(1, "Time: Day", "Fixed time (client only)", () -> Gros.timeDay, Gros::toggleTime,
            new Slider("Time", "timeValue", 0f, 24000f, 6000f)),
        new Module(1, "Watermark", "Rainbow GROS", () -> Gros.watermark, () -> Gros.watermark = !Gros.watermark),
        new Module(1, "Zoom", "Hold V", () -> Gros.zoom, () -> Gros.zoom = !Gros.zoom,
            new Slider("FOV", "zoomFov", 10f, 60f, 30f)),
        new Module(2, "Aura", "Orbiting sparks", () -> Gros.aura, () -> Gros.aura = !Gros.aura),
        new Module(2, "Jump Circles", "Ring on jump", () -> Gros.jumpCircles, () -> Gros.jumpCircles = !Gros.jumpCircles),
        new Module(2, "Trails", "Glowing trail", () -> Gros.trails, () -> Gros.trails = !Gros.trails),
        new Module(3, "Hit Particles", "Sparks on hit", () -> Gros.hits, () -> Gros.hits = !Gros.hits),
        new Module(3, "Hit Marker", "X on hit", () -> Gros.hitMarker, () -> Gros.hitMarker = !Gros.hitMarker),
        new Module(3, "Hitboxes", "Show hitboxes", () -> Gros.hitboxes, Gros::toggleHitboxes),
        new Module(4, "FPS", "FPS counter", () -> Gros.fps, () -> Gros.fps = !Gros.fps),
        new Module(4, "Coordinates", "XYZ on screen", () -> Gros.coords, () -> Gros.coords = !Gros.coords),
        new Module(4, "Streamer Mode", "Hide coordinates", () -> Gros.streamer, () -> Gros.streamer = !Gros.streamer),
        new Module(4, "Friends", "Friends online", () -> Gros.friends, () -> Gros.friends = !Gros.friends),
        new Module(4, "Event/Mine", "Saved points", () -> Gros.points, () -> Gros.points = !Gros.points),
        new Module(4, "Pickup Log", "Item pickups", () -> Gros.pickup, () -> Gros.pickup = !Gros.pickup),
        new Module(5, "Auto Sprint", "Forward = sprint", () -> Gros.sprint, () -> Gros.sprint = !Gros.sprint),
        new Module(5, "Auto Respawn", "Respawn instantly", () -> Gros.respawn, () -> Gros.respawn = !Gros.respawn),
        new Module(5, "FPS Boost", "Lower settings", () -> Gros.boost, Gros::toggleBoost));

    // ---------- стан ----------
    private record Hit(int x, int y, int w, int h, Runnable action, Slider slider, boolean content) {}
    private final List<Hit> hits = new ArrayList<>();
    private Slider dragging;
    private Hit dragHit;
    private float scroll;
    private int contentHeight;
    private boolean focused;
    private final StringBuilder input = new StringBuilder();

    public Menu() {
        super(Text.literal("Gros"));
    }

    // ---------- геометрія ----------
    private int pw() { return Math.min(width - 20, 560); }
    private int ph() { return Math.min(height - 20, 320); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }
    private static final int SB = 112;

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void round(DrawContext c, int x1, int y1, int x2, int y2, int r, int color) {
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - d * d));
            c.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
            c.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, color);
        }
        c.fill(x1, y1 + r, x2, y2 - r, color);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) MathHelper.lerp(t, (a >> 16) & 255, (b >> 16) & 255);
        int g = (int) MathHelper.lerp(t, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) MathHelper.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(textRenderer, s, x, y, color, false);
    }

    private void bigText(DrawContext c, String s, int x, int y, float scale, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawText(textRenderer, s, 0, 0, color, true);
        c.getMatrices().pop();
    }

    private void button(DrawContext c, int x, int y, int w, int h, String label, int mx, int my, Runnable action, boolean content) {
        boolean over = in(mx, my, x, y, w, h);
        round(c, x, y, x + w, y + h, 3, over ? 0xFFEDEDF5 : 0xFFD8D8E4);
        text(c, label, x + (w - textRenderer.getWidth(label)) / 2, y + (h - 8) / 2, 0xFF101014);
        hits.add(new Hit(x, y, w, h, action, null, content));
    }

    // ---------- малювання ----------
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        hits.clear();
        int x0 = px(), y0 = py(), W = pw(), H = ph();

        round(c, x0 - 1, y0 - 1, x0 + W + 1, y0 + H + 1, 8, 0x30FFFFFF);
        round(c, x0, y0, x0 + W, y0 + H, 8, 0xEB0B0B0F);

        // бокова панель
        round(c, x0 + 5, y0 + 5, x0 + SB, y0 + H - 5, 6, 0xF2060608);
        bigText(c, "Gros", x0 + 14, y0 + 13, 1.4f, 0xFFFFFFFF);
        text(c, "Client categories", x0 + 13, y0 + 36, 0xFF70707C);
        for (int i = 0; i < CATS.length; i++) sidebarItem(c, i, CATS[i], y0 + 48 + i * 17, mx, my);
        text(c, "Settings", x0 + 13, y0 + 48 + 6 * 17 + 8, 0xFF70707C);
        for (int j = 0; j < PAGES.length; j++) sidebarItem(c, 6 + j, PAGES[j], y0 + 48 + 6 * 17 + 20 + j * 17, mx, my);

        // верхня панель
        int cx = x0 + SB + 10, cw = W - SB - 18;
        round(c, cx, y0 + 6, cx + cw, y0 + 28, 5, 0xF2060608);
        text(c, page < 6 ? CATS[page] : PAGES[page - 6], cx + 8, y0 + 13, 0xFFFFFFFF);
        int fx = cx + cw - 156, fw = 150;
        round(c, fx, y0 + 9, fx + fw, y0 + 25, 4, focused ? 0xFF22222C : 0xFF14141A);
        String ph = page == 7 ? "Nickname + Enter" : page == 6 ? "Config name + Enter" : "Search";
        String shown = input.length() > 0 ? input + (focused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "") : (focused ? "_" : ph);
        text(c, shown, fx + 6, y0 + 14, input.length() > 0 ? 0xFFFFFFFF : 0xFF70707C);
        hits.add(new Hit(fx, y0 + 9, fw, 16, () -> focused = true, null, false));

        // вміст
        int ax = cx, ay = y0 + 34, aw = cw, ah = H - 42;
        c.enableScissor(ax, ay, ax + aw, ay + ah);
        if (page < 6) drawModules(c, ax, ay, aw, ah, mx, my);
        else if (page == 6) drawConfigs(c, ax, ay, aw, ah, mx, my);
        else if (page == 7) drawFriends(c, ax, ay, aw, ah, mx, my);
        else drawWaypoints(c, ax, ay, aw, ah, mx, my);
        c.disableScissor();

        float tm = System.currentTimeMillis() / 3000f;
        for (int i = 0; i < W / 10; i++)
            c.fill(x0 + 8 + i * 10, y0 + H - 2, x0 + 18 + i * 10, y0 + H - 1, 0xFF000000 | MathHelper.hsvToRgb((tm + i * 0.012f) % 1f, 0.55f, 1f));
    }

    private void sidebarItem(DrawContext c, int index, String label, int y, int mx, int my) {
        int x = px() + 9, w = SB - 14;
        boolean sel = page == index, over = in(mx, my, x, y, w, 15);
        if (sel) round(c, x, y, x + w, y + 15, 4, 0xFF1C1C24);
        else if (over) round(c, x, y, x + w, y + 15, 4, 0xFF121218);
        text(c, label, x + 7, y + 4, sel ? 0xFFFFFFFF : over ? 0xFFD0D0DA : 0xFF9A9AA8);
        if (index < 6) {
            int n = 0;
            for (Module m : modules) if (index == 0 || m.category == index) n++;
            String s = String.valueOf(n);
            if (sel) {
                round(c, x + w - 18, y + 2, x + w - 3, y + 13, 4, 0xFFFFFFFF);
                text(c, s, x + w - 10 - textRenderer.getWidth(s) / 2, y + 4, 0xFF101014);
            }
        }
        final int target = index;
        hits.add(new Hit(x, y, w, 15, () -> { page = target; scroll = 0; input.setLength(0); }, null, false));
    }

    private void drawModules(DrawContext c, int ax, int ay, int aw, int ah, int mx, int my) {
        String q = input.toString().toLowerCase();
        int cols = aw >= 330 ? 3 : 2, gap = 6, colW = (aw - gap * (cols - 1)) / cols;
        int[] colY = new int[cols];
        for (Module m : modules) {
            if (page != 0 && m.category != page) continue;
            if (!q.isEmpty() && !m.name.toLowerCase().contains(q)) continue;
            int col = 0;
            for (int i = 1; i < cols; i++) if (colY[i] < colY[col]) col = i;
            int x = ax + col * (colW + gap), y = ay + colY[col] - (int) scroll;
            int h = 28 + m.sliders.length * 22 + 4;
            colY[col] += h + gap;

            boolean on = m.on.getAsBoolean();
            if (m.anim < 0) m.anim = on ? 1f : 0f;
            m.anim += ((on ? 1f : 0f) - m.anim) * 0.35f;
            round(c, x, y, x + colW, y + h, 5, 0xFF111117);
            text(c, m.name, x + 8, y + 6, on ? 0xFFFFFFFF : 0xFFC4C4D0);
            text(c, m.desc, x + 8, y + 17, 0xFF6A6A78);
            int tx = x + colW - 30, ty = y + 8;
            round(c, tx, ty, tx + 22, ty + 11, 5, mix(0xFF2A2A34, 0xFFFFFFFF, m.anim));
            int kx = tx + 2 + (int) (m.anim * 11);
            round(c, kx, ty + 2, kx + 7, ty + 9, 3, mix(0xFFFFFFFF, 0xFF101014, m.anim));
            hits.add(new Hit(x, y, colW, 26, m.toggle, null, true));

            for (int i = 0; i < m.sliders.length; i++) {
                Slider s = m.sliders[i];
                int sy = y + 28 + i * 22;
                float v = s.get();
                text(c, s.name, x + 8, sy, 0xFFA0A0AE);
                String vs = Math.abs(s.max) >= 100 ? String.valueOf((int) v) : String.format("%.2f", v);
                text(c, vs, x + colW - 8 - textRenderer.getWidth(vs), sy, 0xFFFFFFFF);
                int tx2 = x + 8, tw = colW - 16, trackY = sy + 12;
                c.fill(tx2, trackY, tx2 + tw, trackY + 2, 0xFF2A2A34);
                int pos = (int) ((v - s.min) / (s.max - s.min) * tw);
                c.fill(tx2, trackY, tx2 + pos, trackY + 2, 0xFFFFFFFF);
                round(c, tx2 + pos - 3, trackY - 3, tx2 + pos + 3, trackY + 5, 3, 0xFFFFFFFF);
                hits.add(new Hit(tx2, sy + 8, tw, 12, null, s, true));
            }
        }
        int max = 0;
        for (int v : colY) max = Math.max(max, v);
        contentHeight = max;
        scroll = MathHelper.clamp(scroll, 0, Math.max(0, contentHeight - ah));
    }

    private void row(DrawContext c, int x, int y, int w, String left, String right) {
        round(c, x, y, x + w, y + 24, 5, 0xFF111117);
        text(c, left, x + 8, y + 8, 0xFFFFFFFF);
        if (right != null) text(c, right, x + w - 8 - textRenderer.getWidth(right), y + 8, 0xFF8A8A98);
    }

    private void drawConfigs(DrawContext c, int ax, int ay, int aw, int ah, int mx, int my) {
        int y = ay;
        row(c, ax, y, aw, "Type a name above and press Enter to save", null);
        y += 30;
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("gros");
        try (var files = Files.exists(dir) ? Files.list(dir) : java.util.stream.Stream.<Path>empty()) {
            for (Path p : (Iterable<Path>) files.sorted()::iterator) {
                String name = p.getFileName().toString();
                if (!name.endsWith(".properties")) continue;
                name = name.substring(0, name.length() - 11);
                row(c, ax, y, aw, name, null);
                final String n = name;
                button(c, ax + aw - 50, y + 4, 42, 16, "Load", mx, my, () -> Commands.handle(".cfg load " + n), true);
                y += 30;
            }
        } catch (Exception ignored) {
        }
    }

    private void drawFriends(DrawContext c, int ax, int ay, int aw, int ah, int mx, int my) {
        int y = ay;
        row(c, ax, y, aw, "Type a nickname above and press Enter to add", null);
        y += 30;
        for (String f : new ArrayList<>(Extras.friendList())) {
            row(c, ax, y, aw, f, null);
            button(c, ax + aw - 62, y + 4, 54, 16, "Remove", mx, my, () -> Commands.handle(".friend remove " + f), true);
            y += 30;
        }
    }

    private void drawWaypoints(DrawContext c, int ax, int ay, int aw, int ah, int mx, int my) {
        int y = ay;
        for (String name : new String[] {"Event", "Mine"}) {
            String v = Config.data.getProperty(name);
            row(c, ax, y, aw, name + ": " + (v == null ? "not set" : v), null);
            button(c, ax + aw - 72, y + 4, 64, 16, "Set here", mx, my, () -> Extras.setPoint(MinecraftClient.getInstance(), name), true);
            y += 30;
        }
    }

    // ---------- керування ----------
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX, my = (int) mouseY;
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        boolean wasFocused = focused;
        focused = false;
        int ay = py() + 34, ah = ph() - 42;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!in(mx, my, h.x(), h.y(), h.w(), h.h())) continue;
            if (h.content() && !in(mx, my, px() + SB + 10, ay, pw() - SB - 18, ah)) continue;
            if (h.slider() != null) {
                dragging = h.slider();
                dragHit = h;
                setSlider(mx);
            } else {
                h.action().run();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button) || wasFocused;
    }

    private void setSlider(int mx) {
        float t = MathHelper.clamp((mx - dragHit.x()) / (float) dragHit.w(), 0f, 1f);
        float v = dragging.min + t * (dragging.max - dragging.min);
        dragging.set(Math.abs(dragging.max) >= 100 ? Math.round(v) : Math.round(v * 100f) / 100f);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging != null) {
            setSlider((int) mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null) Config.save();
        dragging = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, scroll - (float) vertical * 14f);
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (focused && chr >= 32 && input.length() < 24) {
            input.append(chr);
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        if (focused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && input.length() > 0) {
                input.setLength(input.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                String v = input.toString().trim();
                if (!v.isEmpty() && page == 7) Commands.handle(".friend add " + v.replace(' ', '_'));
                if (!v.isEmpty() && page == 6) Commands.handle(".cfg save " + v.replace(' ', '_'));
                if (page == 6 || page == 7) input.setLength(0);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                focused = false;
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
