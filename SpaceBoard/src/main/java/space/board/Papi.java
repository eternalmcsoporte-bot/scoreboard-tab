package space.board;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;

/** Se carga solo si PlaceholderAPI está instalado. */
final class Papi {
    private Papi() {}
    static String set(Player p, String s) { return PlaceholderAPI.setPlaceholders(p, s); }
}
