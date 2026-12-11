package gros;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class Menu extends Screen {
    private record Option(String name, BooleanSupplier on, Runnable toggle) {}

    private static final String[] TABS = {"Cosmetics", "Visuals", "HUD", "Utilities"};
    private static int tab = 0;

    private final List<List<Option>> pages = List.of(
        List.of(
            new Option("Mask", () -> Gros.mask, () -> Gros.mask = !Gros.mask),
            new Option("Wings", () -> Gros.wings, () -> Gros.wings = !Gros.wings),
            new Option("Backpack", () -> Gros.backpack, () -> Gros.backpack = !Gros.backpack),
            new Option("Cape", () -> Gros.cape, () -> Gros.cape = !Gros.cape),
            new Option("Pet", () -> Gros.pet, () -> Gros.pet = !Gros.pet)),
        List.of(
            new Option("Fullbright", () -> Gros.bright, Gros::toggleBright),
            new Option("Hit Particles", () -> Gros.hits, () -> Gros.hits = !Gros.hits),
            new Option("ViewModel", () -> Gros.viewmodel, () -> Gros.viewmodel = !Gros.viewmodel)),
        List.of(
            new Option("FPS", () -> Gros.fps, () -> Gros.fps = !Gros.fps),
            new Option("Coordinates", () -> Gros.coords, () -> Gros.coords = !Gros.coords),
            new Option("Streamer Mode", () -> Gros.streamer, () -> Gros.streamer = !Gros.streamer),
            new Option("Friends", () -> Gros.friends, () -> Gros.friends = !Gros.friends),
            new Option("Event/Mine", () -> Gros.points, () -> Gros.points = !Gros.points)),
        List.of(
            new Option("Auto Sprint", () -> Gros.sprint, () -> Gros.sprint = !Gros.sprint),
            new Option("Auto Respawn", () -> Gros.respawn, () -> Gros.respawn = !Gros.respawn),
            new Option("FPS Boost", () -> Gros.boost, Gros::toggleBoost)));

    public Menu() {
        super(Text.literal("Gros"));
    }

    private int left() { return width / 2 - 150; }
    private int top() { return height / 2 - 80; }
    private int cardX(int i) { return left() + 8 + (i % 2) * 146; }
    private int cardY(int i) { return top() + 34 + (i / 2) * 28; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = left(), y = top();
        context.fill(x, y, x + 300, y + 160, 0xF20B0B0D);
        context.drawText(textRenderer, "Gros", x + 10, y + 11, 0xFFFFFFFF, false);

        for (int t = 0; t < TABS.length; t++) {
            int tx = x + 40 + t * 64;
            if (t == tab) context.fill(tx, y + 6, tx + 58, y + 22, 0xFF2A2A30);
            context.drawText(textRenderer, TABS[t], tx + 8, y + 10, t == tab ? 0xFFFFFFFF : 0xFF77777F, false);
        }

        List<Option> options = pages.get(tab);
        for (int i = 0; i < options.size(); i++) {
            Option o = options.get(i);
            int cx = cardX(i), cy = cardY(i);
            boolean on = o.on().getAsBoolean();
            context.fill(cx, cy, cx + 138, cy + 22, 0xFF18181C);
            context.drawText(textRenderer, o.name(), cx + 7, cy + 7, 0xFFDDDDDD, false);
            context.fill(cx + 108, cy + 6, cx + 130, cy + 16, on ? 0xFF3D8BFF : 0xFF44444A);
            int knob = on ? cx + 121 : cx + 109;
            context.fill(knob, cy + 7, knob + 8, cy + 15, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int t = 0; t < TABS.length; t++) {
                int tx = left() + 40 + t * 64;
                if (inside(mouseX, mouseY, tx, top() + 6, 58, 16)) {
                    tab = t;
                    return true;
                }
            }
            List<Option> options = pages.get(tab);
            for (int i = 0; i < options.size(); i++) {
                if (inside(mouseX, mouseY, cardX(i), cardY(i), 138, 22)) {
                    options.get(i).toggle().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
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
