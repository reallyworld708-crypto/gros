package gros;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;

public class ViewModel {
    private static float get(String key, float def) {
        try {
            return Float.parseFloat(Config.data.getProperty(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static void apply(MatrixStack matrices, Hand hand) {
        if (!Gros.viewmodel) return;
        float side = hand == Hand.MAIN_HAND ? 1 : -1;
        matrices.translate(side * get("vmX", 0.1f), get("vmY", -0.05f), get("vmZ", -0.2f));
    }
}
