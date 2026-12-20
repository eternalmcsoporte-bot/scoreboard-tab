package space.board;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

/** PlaceholderAPI por reflexión: no hace falta descargarlo para compilar. Solo se usa si está instalado. */
final class Papi {
    private static Method set;
    private static boolean failed;

    private Papi() {}

    static String set(Player p, String s) {
        if (failed) return s;
        try {
            if (set == null) {
                Class<?> c = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
                set = c.getMethod("setPlaceholders", OfflinePlayer.class, String.class);
            }
            return (String) set.invoke(null, p, s);
        } catch (Throwable t) {
            failed = true;
            return s;
        }
    }
}
