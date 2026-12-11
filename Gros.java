package gros;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class Gros implements ClientModInitializer {
    static boolean wings = true, backpack = true, mask = true, cape = false, bright = false;
    static boolean fps = false, coords = false;

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, "Грос"));
    }

    static void toggleBright() {
        bright = !bright;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!bright && client.player != null) client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }

    @Override
    public void onInitializeClient() {
        KeyBinding w = key("Крила", GLFW.GLFW_KEY_H);
        KeyBinding b = key("Рюкзак", GLFW.GLFW_KEY_J);
        KeyBinding m = key("Маска", GLFW.GLFW_KEY_K);
        KeyBinding c = key("Плащ", GLFW.GLFW_KEY_N);
        KeyBinding f = key("Fullbright", GLFW.GLFW_KEY_G);

        KeyBinding menu = key("Меню", GLFW.GLFW_KEY_RIGHT_SHIFT);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (w.wasPressed()) wings = !wings;
            while (b.wasPressed()) backpack = !backpack;
            while (m.wasPressed()) mask = !mask;
            while (c.wasPressed()) cape = !cape;
            while (f.wasPressed()) toggleBright();
            while (menu.wasPressed()) client.setScreen(new Menu());
            if (bright && client.player != null) {
                client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            if (fps) context.drawTextWithShadow(mc.textRenderer, "FPS: " + mc.getCurrentFps(), 4, 4, 0xFFFFFFFF);
            if (coords) context.drawTextWithShadow(mc.textRenderer, "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ(), 4, 16, 0xFFFFFFFF);
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new Cosmetics(player));
        });
    }
}
