package gros;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class Menu extends Screen {
    public Menu() {
        super(Text.literal("Грос"));
    }

    @Override
    protected void init() {
        add(0, "Крила", () -> Gros.wings, () -> Gros.wings = !Gros.wings);
        add(1, "Рюкзак", () -> Gros.backpack, () -> Gros.backpack = !Gros.backpack);
        add(2, "Маска", () -> Gros.mask, () -> Gros.mask = !Gros.mask);
        add(3, "Плащ", () -> Gros.cape, () -> Gros.cape = !Gros.cape);
        add(4, "Fullbright", () -> Gros.bright, Gros::toggleBright);
    }

    private void add(int row, String name, BooleanSupplier on, Runnable toggle) {
        addDrawableChild(ButtonWidget.builder(label(name, on), button -> {
            toggle.run();
            button.setMessage(label(name, on));
        }).dimensions(width / 2 - 75, height / 2 - 60 + row * 24, 150, 20).build());
    }

    private static Text label(String name, BooleanSupplier on) {
        return Text.literal(name + ": " + (on.getAsBoolean() ? "§aУВІМК" : "§cВИМК"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 80, 0xBE96FF);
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
    public boolean shouldPause() {
        return false;
    }
}
