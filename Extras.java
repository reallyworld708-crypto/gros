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
