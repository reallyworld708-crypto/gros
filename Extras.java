package gros;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public class Extras {
    static Set<String> friendList() {
        Set<String> set = new LinkedHashSet<>(Arrays.asList(Config.data.getProperty("friendList", "").split(",")));
        set.remove("");
        return set;
    }

    static void toggleFriend(MinecraftClient mc) {
        if (!(mc.targetedEntity instanceof PlayerEntity other)) return;
        String name = other.getGameProfile().getName();
        Set<String> set = friendList();
        boolean added = set.add(name);
        if (!added) set.remove(name);
        Config.data.setProperty("friendList", String.join(",", set));
        Config.save();
        mc.player.sendMessage(Text.literal((added ? "Friend added: " : "Friend removed: ") + name), true);
    }

    static void setPoint(MinecraftClient mc, String name) {
        if (mc.player == null) return;
        BlockPos p = mc.player.getBlockPos();
        Config.data.setProperty(name, p.getX() + " " + p.getY() + " " + p.getZ());
        Config.save();
        mc.player.sendMessage(Text.literal(name + " saved"), true);
    }

    private static final java.util.Map<String, Integer> last = new java.util.HashMap<>();
    private static final java.util.List<String> log = new java.util.ArrayList<>();
    private static final java.util.List<Long> logTime = new java.util.ArrayList<>();

    static void trackPickups(MinecraftClient mc) {
        if (mc.player == null) {
            last.clear();
            return;
        }
        java.util.Map<String, Integer> now = new java.util.HashMap<>();
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            var stack = inv.getStack(i);
            if (!stack.isEmpty()) now.merge(stack.getName().getString(), stack.getCount(), Integer::sum);
        }
        if (!last.isEmpty() || mc.player.age > 40) {
            for (var e : now.entrySet()) {
                int diff = e.getValue() - last.getOrDefault(e.getKey(), 0);
                if (diff > 0 && !last.isEmpty()) {
                    log.add("+" + diff + " " + e.getKey());
                    logTime.add(System.currentTimeMillis());
                }
            }
        }
        last.clear();
        last.putAll(now);
        while (!logTime.isEmpty() && (System.currentTimeMillis() - logTime.get(0) > 5000 || log.size() > 6)) {
            log.remove(0);
            logTime.remove(0);
        }
    }

    static void drawPickups(MinecraftClient mc, DrawContext context) {
        if (!Gros.pickup || Gros.streamer) return;
        int y = 80;
        for (String line : log) {
            context.drawTextWithShadow(mc.textRenderer, line, 4, y, 0xFFB5FFB5);
            y += 11;
        }
    }

    private static int oldFov = -1;

    static void effects(MinecraftClient mc, boolean zoomHeld) {
        if (mc.player == null || mc.world == null) return;
        var fov = mc.options.getFov();
        if (Gros.zoom && zoomHeld) {
            if (oldFov < 0) oldFov = fov.getValue();
            fov.setValue((int) Config.f("zoomFov", 30f));
        } else if (oldFov >= 0) {
            fov.setValue(oldFov);
            oldFov = -1;
        }
        if (Gros.aura) {
            double t = System.currentTimeMillis() / 400.0;
            for (int i = 0; i < 3; i++) {
                double a = t + i * Math.PI * 2 / 3;
                double y = mc.player.getY() + 1.0 + Math.sin(t * 0.7 + i) * 0.8;
                var type = i == 1 ? net.minecraft.particle.ParticleTypes.SOUL_FIRE_FLAME : net.minecraft.particle.ParticleTypes.END_ROD;
                mc.world.addParticle(type, mc.player.getX() + Math.cos(a) * 0.9, y, mc.player.getZ() + Math.sin(a) * 0.9, 0, 0, 0);
            }
        }
    }

    static void drawVisuals(MinecraftClient mc, DrawContext context) {
        if (mc.player == null || mc.options.hudHidden) return;
        float time = System.currentTimeMillis() / 1000f;
        if (Gros.watermark) {
            String word = "GROS";
            int x = mc.getWindow().getScaledWidth() - 6 - mc.textRenderer.getWidth(word) - 2;
            for (int i = 0; i < word.length(); i++) {
                String ch = word.substring(i, i + 1);
                int color = 0xFF000000 | net.minecraft.util.math.MathHelper.hsvToRgb(((time * 0.3f) + i * 0.12f) % 1f, 0.6f, 1f);
                context.drawTextWithShadow(mc.textRenderer, ch, x, 6, color);
                x += mc.textRenderer.getWidth(ch) + 1;
            }
        }
        long since = System.currentTimeMillis() - Gros.hitTime;
        if (Gros.hitMarker && since < 250) {
            int cx = mc.getWindow().getScaledWidth() / 2, cy = mc.getWindow().getScaledHeight() / 2;
            int alpha = (int) (255 * (1f - since / 250f));
            int color = (alpha << 24) | 0xFFFFFF;
            for (int i = 3; i <= 8; i++) {
                context.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
                context.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
                context.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
                context.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
            }
        }
    }

    static void draw(MinecraftClient mc, DrawContext context) {
        int y = 28;
        if (Gros.points && !Gros.streamer) {
            for (String name : new String[] {"Event", "Mine"}) {
                String value = Config.data.getProperty(name);
                if (value == null) continue;
                String[] p = value.split(" ");
                double dx = Integer.parseInt(p[0]) - mc.player.getX();
                double dz = Integer.parseInt(p[2]) - mc.player.getZ();
                context.drawTextWithShadow(mc.textRenderer, name + ": " + value + " (" + (int) Math.sqrt(dx * dx + dz * dz) + "m)", 4, y, 0xFFFFD75E);
                y += 12;
            }
        }
        if (Gros.friends && !Gros.streamer && mc.getNetworkHandler() != null) {
            Set<String> set = friendList();
            for (var entry : mc.getNetworkHandler().getPlayerList()) {
                String name = entry.getProfile().getName();
                if (set.contains(name)) {
                    context.drawTextWithShadow(mc.textRenderer, "Friend online: " + name, 4, y, 0xFF7CFF7C);
                    y += 12;
                }
            }
        }
    }
}
