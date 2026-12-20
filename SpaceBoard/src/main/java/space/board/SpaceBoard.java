package space.board;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import space.common.Ranks;
import space.common.Text;

import java.util.Locale;

public final class SpaceBoard extends JavaPlugin implements Listener, CommandExecutor {
    private Styles styles;
    private Boards boards;
    private boolean papi;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        styles = new Styles(this);
        boards = new Boards(this);
        papi = getServer().getPluginManager().getPlugin("PlaceholderAPI") != null;
        getServer().getPluginManager().registerEvents(this, this);
        for (String c : new String[]{"rankstyle", "sb", "spaceboard"}) getCommand(c).setExecutor(this);
        for (Player p : getServer().getOnlinePlayers()) boards.join(p);
        schedule();
        getLogger().info("Listo." + (papi ? " PlaceholderAPI detectado." : ""));
    }

    private void schedule() {
        getServer().getScheduler().cancelTasks(this);
        long up = Math.max(1, getConfig().getLong("update-seconds", 1)) * 20L;
        long rk = Math.max(1, getConfig().getLong("rank-check-seconds", 2)) * 20L;
        getServer().getScheduler().runTaskTimer(this, boards::updateAll, up, up);
        getServer().getScheduler().runTaskTimer(this, boards::updateTab, 20L, Math.max(up, 40L));
        getServer().getScheduler().runTaskTimer(this, boards::checkRanks, rk, rk);
    }

    public Styles styles() { return styles; }
    public boolean papi() { return papi; }

    @EventHandler public void onJoin(PlayerJoinEvent e) { boards.join(e.getPlayer()); }
    @EventHandler public void onQuit(PlayerQuitEvent e) { boards.quit(e.getPlayer()); }

    // ---------- Chat ----------
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent e) {
        if (!getConfig().getBoolean("chat.enabled", true)) return;
        Player p = e.getPlayer();
        String raw = PlainTextComponentSerializer.plainText().serialize(e.message());
        Ranks.Info info = Ranks.of(p);
        String pre = styles.prefix(info);
        if ((pre == null || pre.isEmpty()) && info.name().isEmpty()) pre = getConfig().getString("chat.default-prefix", "");
        Component prefix = pre == null || pre.isEmpty() ? Component.empty() : Text.parse(pre + " ");
        Component name = Component.text(p.getName(), styles.nameColor(info));
        Component msg = message(p, raw);
        String fmt = getConfig().getString("chat.format", "<prefix><name><dark_gray> » <white><message>");
        Component line = Text.parse(fmt, Placeholder.component("prefix", prefix), Placeholder.component("name", name), Placeholder.component("message", msg));
        e.renderer(ChatRenderer.viewerUnaware((source, sourceName, message) -> line));
    }

    /** Aplica solo los formatos que el jugador tiene permitidos (spaceboard.chat.*) */
    private static Component message(Player p, String raw) {
        boolean color = p.hasPermission("spaceboard.chat.color"), hex = p.hasPermission("spaceboard.chat.hex");
        boolean fmt = p.hasPermission("spaceboard.chat.format"), grad = p.hasPermission("spaceboard.chat.gradient");
        if (!(color || hex || fmt || grad)) return Component.text(raw);
        String s = raw;
        if (!hex) s = s.replaceAll("(?i)&#[0-9a-f]{6}", "").replaceAll("(?i)<#[0-9a-f]{6}>", "");
        if (!color) s = s.replaceAll("(?i)&[0-9a-f]", "");
        if (!fmt) s = s.replaceAll("(?i)&[k-or]", "");
        TagResolver.Builder b = TagResolver.builder().resolver(StandardTags.reset());
        if (color || hex) b.resolver(StandardTags.color());
        if (fmt) b.resolver(StandardTags.decorations());
        if (grad) { b.resolver(StandardTags.gradient()); b.resolver(StandardTags.rainbow()); }
        return MiniMessage.builder().tags(b.build()).build().deserialize(Text.legacyToMini(s));
    }

    // ---------- Comandos ----------
    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "sb" -> {
                if (!(s instanceof Player p)) return true;
                boolean on = boards.toggle(p);
                p.sendMessage(Text.parse(on ? "&aScoreboard activado." : "&cScoreboard desactivado."));
            }
            case "spaceboard" -> {
                if (!s.hasPermission("spaceboard.admin")) return true;
                reloadConfig(); styles.reload(); boards.refreshStyles(); boards.rebuildAll(); schedule();
                s.sendMessage(Text.parse("&aSpaceBoard recargado."));
            }
            case "rankstyle" -> rankStyle(s, a);
            default -> { return false; }
        }
        return true;
    }

    private void rankStyle(CommandSender s, String[] a) {
        if (a.length < 2) {
            s.sendMessage(Text.parse("&cUso: &f/rankstyle <rango> prefijo <texto> &7· &f/rankstyle <rango> nombre <color> &7· &f/rankstyle <rango> ver|quitar"));
            s.sendMessage(Text.parse("&7Ej: &f/rankstyle admin prefijo <gradient:#ff0000:#ffaa00><bold>[ADMIN]</bold></gradient>"));
            return;
        }
        String rank = a[0].toLowerCase(Locale.ROOT);
        switch (a[1].toLowerCase(Locale.ROOT)) {
            case "prefijo" -> {
                if (a.length < 3) { s.sendMessage(Text.parse("&cEscribe el prefijo.")); return; }
                styles.set(rank, "prefix", String.join(" ", java.util.Arrays.copyOfRange(a, 2, a.length)));
                s.sendMessage(Text.parse("&aPrefijo de &f" + rank + "&a: ").append(Text.parse(styles.prefixRaw(rank))));
            }
            case "nombre" -> {
                if (a.length < 3) { s.sendMessage(Text.parse("&cEscribe un color (&e, #ffaa00, gold…).")); return; }
                styles.set(rank, "name", a[2]);
                s.sendMessage(Text.parse("&aColor del nombre de &f" + rank + "&a: &f" + a[2] + " &7(en el tab y sobre la cabeza se redondea a uno de los 16 colores)"));
            }
            case "quitar" -> { styles.clear(rank); s.sendMessage(Text.parse("&aEstilo de &f" + rank + " &aborrado (usa el de SpaceMod).")); }
            default -> {
                String pr = styles.prefixRaw(rank), nm = styles.nameRaw(rank);
                s.sendMessage(Text.parse("&7Estilo de &f" + rank + "&7: prefijo = ").append(pr == null ? Component.text("(el de SpaceMod)") : Text.parse(pr))
                        .append(Component.text(" · nombre = " + (nm == null ? "blanco" : nm))));
                return;
            }
        }
        boards.refreshStyles();
    }
}
