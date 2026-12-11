package gros;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import org.lwjgl.glfw.GLFW;

public class Gros implements ClientModInitializer {
    static boolean bright = false;
    static boolean fps = false, coords = false;
    static boolean hits = false, streamer = false, sprint = false, respawn = false;
    static boolean friends = true, points = true;
    static boolean viewmodel = false, hitboxes = false, pickup = true;
    static boolean timeDay = false, jumpCircles = false, trails = false;
    static boolean aura = false, watermark = true, hitMarker = true, zoom = true;
    static long hitTime = 0;
    private static boolean wasGround = true;

    static void toggleTime() {
        timeDay = !timeDay;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!timeDay && mc.world != null) mc.world.setTime(mc.world.getTime(), mc.world.getTimeOfDay(), true);
    }

    static void toggleHitboxes() {
        hitboxes = !hitboxes;
        MinecraftClient.getInstance().getEntityRenderDispatcher().setRenderHitboxes(hitboxes);
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, "Gros"));
    }

    static boolean boost = false;
    private static CloudRenderMode oldClouds;
    private static boolean oldShadows;
    private static int oldView, oldSimulation, oldBlend;

    static void toggleBoost() {
        boost = !boost;
        GameOptions o = MinecraftClient.getInstance().options;
        if (boost) {
            oldClouds = o.getCloudRenderMode().getValue();
            oldShadows = o.getEntityShadows().getValue();
            oldView = o.getViewDistance().getValue();
            oldSimulation = o.getSimulationDistance().getValue();
            oldBlend = o.getBiomeBlendRadius().getValue();
        }
        o.getCloudRenderMode().setValue(boost ? CloudRenderMode.OFF : oldClouds);
        o.getEntityShadows().setValue(boost ? false : oldShadows);
        o.getViewDistance().setValue(boost ? Math.min(oldView, 8) : oldView);
        o.getSimulationDistance().setValue(boost ? Math.min(oldSimulation, 5) : oldSimulation);
        o.getBiomeBlendRadius().setValue(boost ? 0 : oldBlend);
    }

    static void toggleBright() {
        bright = !bright;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!bright && client.player != null) client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !Commands.handle(message));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save());
        KeyBinding friend = key("Add friend", GLFW.GLFW_KEY_Y);
        KeyBinding event = key("Save event point", GLFW.GLFW_KEY_U);
        KeyBinding mine = key("Save mine point", GLFW.GLFW_KEY_I);
        KeyBinding f = key("Fullbright", GLFW.GLFW_KEY_G);
        KeyBinding zoomKey = key("Zoom", GLFW.GLFW_KEY_V);

        KeyBinding menu = key("Menu", GLFW.GLFW_KEY_RIGHT_SHIFT);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Extras.trackPickups(client);
            Extras.effects(client, zoomKey.isPressed());
            if (client.world != null && client.player != null) {
                if (timeDay) client.world.setTime(client.world.getTime(), (long) Config.f("timeValue", 6000f), false);
                var p = client.player;
                if (jumpCircles && wasGround && !p.isOnGround() && p.getVelocity().y > 0) {
                    for (int i = 0; i < 24; i++) {
                        double a = i * Math.PI / 12;
                        client.world.addParticle(ParticleTypes.CRIT, p.getX() + Math.cos(a) * 0.8, p.getY() + 0.05, p.getZ() + Math.sin(a) * 0.8, 0, 0.02, 0);
                    }
                }
                wasGround = p.isOnGround();
                if (trails && p.getVelocity().horizontalLengthSquared() > 0.001) {
                    client.world.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
                }
            }
            while (friend.wasPressed()) Extras.toggleFriend(client);
            while (event.wasPressed()) Extras.setPoint(client, "Event");
            while (mine.wasPressed()) Extras.setPoint(client, "Mine");
            while (f.wasPressed()) toggleBright();
            while (menu.wasPressed()) client.setScreen(new Menu());
            if (client.player != null) {
                if (sprint && client.options.forwardKey.isPressed() && !client.player.horizontalCollision
                        && !client.player.isSneaking() && !client.player.isUsingItem()
                        && client.player.getHungerManager().getFoodLevel() > 6) client.player.setSprinting(true);
                if (respawn && client.currentScreen instanceof DeathScreen) {
                    client.player.requestRespawn();
                    client.setScreen(null);
                }
            }
            if (bright && client.player != null) {
                client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            Extras.draw(mc, context);
            Extras.drawPickups(mc, context);
            Extras.drawVisuals(mc, context);
            if (fps) context.drawTextWithShadow(mc.textRenderer, "FPS: " + mc.getCurrentFps(), 4, 4, 0xFFFFFFFF);
            if (coords && !streamer) context.drawTextWithShadow(mc.textRenderer, "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ(), 4, 16, 0xFFFFFFFF);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) hitTime = System.currentTimeMillis();
            if (hits && world.isClient) {
                for (int i = 0; i < 12; i++) {
                    world.addParticle(ParticleTypes.END_ROD, entity.getX(), entity.getBodyY(0.6), entity.getZ(),
                            (Math.random() - 0.5) * 0.3, Math.random() * 0.2, (Math.random() - 0.5) * 0.3);
                }
            }
            return ActionResult.PASS;
        });

    }
}
