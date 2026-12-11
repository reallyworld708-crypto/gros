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
