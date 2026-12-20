package space.board;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import space.common.Ranks;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/** Estilo de cada rango (styles.yml): prefijo con degradados y color del nombre. Si no hay, usa el de SpaceMod. */
public final class Styles {
    private final File file;
    private YamlConfiguration y;

    public Styles(SpaceBoard plugin) {
        plugin.getDataFolder().mkdirs();
        file = new File(plugin.getDataFolder(), "styles.yml");
        reload();
    }

    public void reload() { y = YamlConfiguration.loadConfiguration(file); }

    public void save() { try { y.save(file); } catch (IOException e) { throw new RuntimeException(e); } }

    public String prefix(Ranks.Info i) {
        String s = i.name().isEmpty() ? null : y.getString(i.name() + ".prefix");
        return s != null ? s : i.prefix();
    }
    public String nameRaw(String rank) { return y.getString(rank + ".name"); }
    public String prefixRaw(String rank) { return y.getString(rank + ".prefix"); }
    public void set(String rank, String key, String value) { y.set(rank + "." + key, value); save(); }
    public void clear(String rank) { y.set(rank, null); save(); }

    public NamedTextColor nameColor(Ranks.Info i) {
        String s = i.name().isEmpty() ? null : y.getString(i.name() + ".name");
        if (s == null) s = "white";
        return parseColor(s);
    }

    /** "&e", "#ffaa00", "gold" -> color de equipo (los equipos solo admiten los 16 colores: el hex se redondea al más cercano) */
    public static NamedTextColor parseColor(String s) {
        s = s.trim();
        if (s.matches("(?i)&[0-9a-f]")) {
            String[] order = {"black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};
            return NamedTextColor.NAMES.valueOr(order[Character.digit(s.charAt(1), 16)], NamedTextColor.WHITE);
        }
        if (s.matches("(?i)#[0-9a-f]{6}")) {
            TextColor c = TextColor.fromHexString(s);
            return c == null ? NamedTextColor.WHITE : NamedTextColor.nearestTo(c);
        }
        return NamedTextColor.NAMES.valueOr(s.toLowerCase(Locale.ROOT), NamedTextColor.WHITE);
    }
}
