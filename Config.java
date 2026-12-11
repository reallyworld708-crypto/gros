package gros;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("gros.properties");
    static final Properties data = new Properties();

    static boolean get(String key, boolean def) {
        return Boolean.parseBoolean(data.getProperty(key, String.valueOf(def)));
    }

    static void load() {
        if (Files.exists(FILE)) {
            try (Reader in = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                data.load(in);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        Gros.bright = get("bright", false);
        Gros.fps = get("fps", false);
        Gros.coords = get("coords", false);
        Gros.hits = get("hits", false);
        Gros.streamer = get("streamer", false);
        Gros.sprint = get("sprint", false);
        Gros.respawn = get("respawn", false);
        Gros.friends = get("friends", true);
        Gros.points = get("points", true);
        Gros.viewmodel = get("viewmodel", false);
        Gros.pickup = get("pickup", true);
        Gros.jumpCircles = get("jumpCircles", false);
        Gros.trails = get("trails", false);
    }

    static void save() {
        boolean[] v = {Gros.bright, Gros.fps, Gros.coords,
                Gros.hits, Gros.streamer, Gros.sprint, Gros.respawn, Gros.friends, Gros.points, Gros.viewmodel, Gros.pickup, Gros.jumpCircles, Gros.trails};
        String[] k = {"bright", "fps", "coords",
                "hits", "streamer", "sprint", "respawn", "friends", "points", "viewmodel", "pickup", "jumpCircles", "trails"};
        for (int i = 0; i < k.length; i++) data.setProperty(k[i], String.valueOf(v[i]));
        try (Writer out = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            data.store(out, "Gros");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
