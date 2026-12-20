package space.common;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Lee el rango de un jugador desde SpaceMod (por reflexión: no hace falta compilar contra él).
 * Sin SpaceMod: sin rango (peso 0; los OP pesan 10000).
 */
public final class Ranks {
    private Ranks() {}

    public record Info(String name, int weight, String prefix) {}
    public static final Info NONE = new Info("", 0, "");

    private static Object store;
    private static Method rankOf, rankName, rankWeight, rankPrefix, weightOf;
    private static boolean tried;

    private static void init() {
        if (tried) return;
        tried = true;
        try {
            Plugin sm = Bukkit.getPluginManager().getPlugin("SpaceMod");
            if (sm == null || !sm.isEnabled()) { tried = false; return; }
            Field f = sm.getClass().getField("store");
            store = f.get(sm);
            rankOf = store.getClass().getMethod("rankOf", String.class);
            Class<?> rc = rankOf.getReturnType();
            rankName = rc.getMethod("name"); rankWeight = rc.getMethod("weight"); rankPrefix = rc.getMethod("prefix");
            weightOf = sm.getClass().getMethod("weightOf", org.bukkit.command.CommandSender.class);
        } catch (Throwable t) {
            store = null;
            Bukkit.getLogger().warning("[SpaceSuite] No pude leer los rangos de SpaceMod: " + t);
        }
    }

    /** Pesa más = más rango. */
    public static Info of(Player p) {
        init();
        if (store == null) return p.isOp() ? new Info("op", 10000, "") : NONE;
        try {
            Object r = rankOf.invoke(store, p.getName());
            int w = (int) weightOf.invoke(Bukkit.getPluginManager().getPlugin("SpaceMod"), p);
            if (r == null) return w > 0 ? new Info("", w, "") : NONE;
            return new Info((String) rankName.invoke(r), w, (String) rankPrefix.invoke(r));
        } catch (Throwable t) { return NONE; }
    }

    public static int weight(Player p) { return of(p).weight(); }
}
