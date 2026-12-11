package gros;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public class Commands {
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("gros");

    /** Повертає true, якщо це команда мода (тоді вона не йде в чат сервера). */
    static boolean handle(String message) {
        String[] a = message.trim().split("\\s+");
        String root = a[0].toLowerCase();
        if (root.equals(".vm")) {
            try {
                float x = Float.parseFloat(a[1]), y = Float.parseFloat(a[2]), z = Float.parseFloat(a[3]);
                Config.data.setProperty("vmX", String.valueOf(x));
                Config.data.setProperty("vmY", String.valueOf(y));
                Config.data.setProperty("vmZ", String.valueOf(z));
                Gros.viewmodel = true;
                Config.save();
                say("ViewModel: " + x + " " + y + " " + z);
            } catch (RuntimeException e) {
                say(".vm <x> <y> <z>, example: .vm 0.1 -0.1 -0.2");
            }
            return true;
        }
        if (!root.equals(".cfg") && !root.equals(".friend")) return false;
        String action = a.length > 1 ? a[1].toLowerCase() : "";
        String arg = a.length > 2 ? a[2] : "";
        if (root.equals(".cfg")) config(action, arg.isEmpty() ? "default" : arg);
        else friend(action, arg);
        return true;
    }

    private static void config(String action, String name) {
        if (!name.matches("[A-Za-z0-9_-]+")) {
            say("Name: only A-Z, 0-9, _ and -");
            return;
        }
        Path file = DIR.resolve(name + ".properties");
        try {
            Files.createDirectories(DIR);
            switch (action) {
                case "save" -> {
                    Config.save();
                    Files.copy(Config.FILE, file, StandardCopyOption.REPLACE_EXISTING);
                    say("Config saved: " + name);
                }
                case "load" -> {
                    if (!Files.exists(file)) {
                        say("No config: " + name);
                        return;
                    }
                    String friends = Config.data.getProperty("friendList", "");
                    Files.copy(file, Config.FILE, StandardCopyOption.REPLACE_EXISTING);
                    Config.data.clear();
                    Config.load();
                    Config.data.setProperty("friendList", friends);
                    MinecraftClient mc = MinecraftClient.getInstance();
                    if (!Gros.bright && mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                    say("Config loaded: " + name);
                }
                case "dir" -> Util.getOperatingSystem().open(DIR.toFile());
                default -> say(".cfg save <name> | .cfg load <name> | .cfg dir");
            }
        } catch (IOException e) {
            say("Config error: " + e.getMessage());
        }
    }

    private static void friend(String action, String name) {
        var set = Extras.friendList();
        if (action.equals("list")) {
            say(set.isEmpty() ? "No friends yet" : "Friends: " + String.join(", ", set));
        } else if ((action.equals("add") || action.equals("remove")) && name.matches("[A-Za-z0-9_]+")) {
            if (action.equals("add")) set.add(name);
            else set.remove(name);
            Config.data.setProperty("friendList", String.join(",", set));
            Config.save();
            say("Friend " + action + ": " + name);
        } else {
            say(".friend add <nick> | .friend remove <nick> | .friend list");
        }
    }

    private static void say(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§d[Gros] §f" + text), false);
    }
}
