package gros;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class Menu extends Screen {
    private record Option(String name, BooleanSupplier on, Runnable toggle) {}

    private static final String[] TABS = {"Visual", "Combat", "HUD", "Utilities"};
    private static int tab = 0;

    private final List<List<Option>> pages = List.of(
        List.of(
            new Option("Fullbright", () -> Gros.bright, Gros::toggleBright),
            new Option("ViewModel", () -> Gros.viewmodel, () -> Gros.viewmodel = !Gros.viewmodel),
            new Option("Time: Day", () -> Gros.timeDay, Gros::toggleTime),
            new Option("Jump Circles", () -> Gros.jumpCircles, () -> Gros.jumpCircles = !Gros.jumpCircles),
            new Option("Trails", () -> Gros.trails, () -> Gros.trails = !Gros.trails)),
        List.of(
            new Option("Hit Particles", () -> Gros.hits, () -> Gros.hits = !Gros.hits),
            new Option("Hitboxes", () -> Gros.hitboxes, Gros::toggleHitboxes)),
        List.of(
            new Option("FPS", () -> Gros.fps, () -> Gros.fps = !Gros.fps),
            new Option("Coordinates", () -> Gros.coords, () -> Gros.coords = !Gros.coords),
            new Option("Streamer Mode", () -> Gros.streamer, () -> Gros.streamer = !Gros.streamer),
            new Option("Friends", () -> Gros.friends, () -> Gros.friends = !Gros.friends),
            new Option("Event/Mine", () -> Gros.points, () -> Gros.points = !Gros.points),
            new Option("Pickup Log", () -> Gros.pickup, () -> Gros.pickup = !Gros.pickup)),
        List.of(
            new Option("Auto Sprint", () -> Gros.sprint, () -> Gros.sprint = !Gros.sprint),
            new Option("Auto Respawn", () -> Gros.respawn, () -> Gros.respawn = !Gros.respawn),
            new Option("FPS Boost", () -> Gros.boost, Gros::toggleBoost)));

    private final float[][] anim = new float[4][8];
    private final boolean[][] ready = new boolean[4][8];

    public Menu() {
        super(Text.literal("Gros"));
    }

    private int px() { return width / 2 - 180; }
    private int py() { return height / 2 - 100; }
    private int tabY(int t) { return py() + 52 + t * 28; }
    private int cardX(int i) { return px() + 98 + (i % 2) * 130; }
    private int cardY(int i) { return py() + 40 + (i / 2) * 32; }

    private static int mix(int a, int b, float t) {
        int r = (int) MathHelper.lerp(t, (a >> 16) & 255, (b >> 16) & 255);
        int g = (int) MathHelper.lerp(t, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) MathHelper.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void big(DrawContext c, String text, int x, int y, float scale, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawText(textRenderer, text, 0, 0, color, true);
        c.getMatrices().pop();
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        int x = px(), y = py();

        // тінь, фон, кольорова лінія зверху
        c.fill(x - 3, y - 3, x + 363, y + 203, 0x50000000);
        c.fillGradient(x, y, x + 360, y + 200, 0xF2181028, 0xF20A0A12);
        c.fill(x, y, x + 180, y + 2, 0xFF6E3CC8);
        c.fill(x + 180, y, x + 360, y + 2, 0xFF00E6DC);

        // бокова панель
        c.fill(x, y + 2, x + 88, y + 200, 0xF00B0912);
        big(c, "GROS", x + 12, y + 14, 1.8f, 0xFFFFFFFF);
        c.drawText(textRenderer, "visual client", x + 12, y + 34, 0xFFBE96FF, false);

        for (int t = 0; t < TABS.length; t++) {
            int ty = tabY(t);
            boolean sel = t == tab, over = in(mx, my, x + 6, ty, 76, 22);
            if (sel) {
                c.fill(x + 6, ty, x + 82, ty + 22, 0x556E3CC8);
                c.fill(x + 6, ty, x + 8, ty + 22, 0xFF9D6BFF);
            } else if (over) {
                c.fill(x + 6, ty, x + 82, ty + 22, 0x33FFFFFF);
            }
            c.drawText(textRenderer, TABS[t], x + 16, ty + 7, sel ? 0xFFFFFFFF : over ? 0xFFDDDDDD : 0xFF8A8A99, false);
        }

        // заголовок вкладки
        big(c, TABS[tab], x + 98, y + 12, 1.4f, 0xFFFFFFFF);
        c.fill(x + 98, y + 32, x + 352, y + 33, 0x33FFFFFF);

        List<Option> options = pages.get(tab);
        for (int i = 0; i < options.size(); i++) {
            Option o = options.get(i);
            int cx = cardX(i), cy = cardY(i);
            boolean on = o.on().getAsBoolean();
            if (!ready[tab][i]) {
                anim[tab][i] = on ? 1f : 0f;
                ready[tab][i] = true;
            }
            anim[tab][i] += ((on ? 1f : 0f) - anim[tab][i]) * 0.35f;
            float k = anim[tab][i];
            boolean over = in(mx, my, cx, cy, 124, 26);

            c.fill(cx, cy, cx + 124, cy + 26, over ? 0xFF261D38 : 0xFF1A1426);
            c.fill(cx, cy, cx + 2, cy + 26, mix(0xFF3A3448, 0xFF9D6BFF, k));
            c.drawText(textRenderer, o.name(), cx + 9, cy + 9, on ? 0xFFFFFFFF : 0xFFB8B8C4, false);

            int tx = cx + 124 - 32, ty = cy + 8;
            c.fill(tx, ty, tx + 24, ty + 10, mix(0xFF3A3448, 0xFF00C8BE, k));
            int kx = tx + 1 + (int) (k * 14);
            c.fill(kx, ty + 1, kx + 8, ty + 9, 0xFFFFFFFF);
        }

        c.drawText(textRenderer, "Right Shift - close", x + 98, y + 186, 0xFF555566, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX, my = (int) mouseY;
        if (button == 0) {
            for (int t = 0; t < TABS.length; t++) {
                if (in(mx, my, px() + 6, tabY(t), 76, 22)) {
                    tab = t;
                    return true;
                }
            }
            List<Option> options = pages.get(tab);
            for (int i = 0; i < options.size(); i++) {
                if (in(mx, my, cardX(i), cardY(i), 124, 26)) {
                    options.get(i).toggle().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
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
