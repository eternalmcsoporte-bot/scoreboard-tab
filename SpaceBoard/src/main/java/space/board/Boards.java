package space.board;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import space.common.Ranks;
import space.common.Text;

import java.util.*;

/**
 * Un scoreboard por jugador con:
 *  - equipos por rango (orden del tab = peso, prefijo y color sobre la cabeza y en el tab)
 *  - sidebar hecho con equipos (solo cambia el texto de lo que cambió: sin parpadeo)
 */
public final class Boards {
    private static final int MAX_LINES = 15;

    private final SpaceBoard plugin;

    private final class PB {
        final Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj;
        final String[] last = new String[MAX_LINES];
        String lastTitle = "";
        int lines = 0;
    }

    private final Map<UUID, PB> boards = new HashMap<>();
    private final Map<UUID, Ranks.Info> current = new HashMap<>();   // rango aplicado a cada jugador
    private final Set<UUID> hidden = new HashSet<>();                 // quien desactivó el sidebar

    public Boards(SpaceBoard plugin) { this.plugin = plugin; }

    // ---------- Equipos de rango ----------
    private static String teamName(Ranks.Info i) {
        if (i.name().isEmpty() && i.weight() == 0) return "9999_z";
        String n = String.format("%04d_%s", Math.max(0, 9999 - Math.min(9999, i.weight())), i.name().isEmpty() ? "op" : i.name());
        return n.length() > 16 ? n.substring(0, 16) : n;
    }

    private void styleTeam(Team t, Ranks.Info i) {
        String pre = plugin.styles().prefix(i);
        if ((pre == null || pre.isEmpty()) && i.name().isEmpty()) pre = plugin.getConfig().getString("chat.default-prefix", "");
        t.prefix(pre == null || pre.isEmpty() ? Component.empty() : Text.parse(pre + " "));
        t.color(plugin.styles().nameColor(i));
    }

    private void place(PB pb, Player target, Ranks.Info info) {
        String tn = teamName(info);
        for (Team t : new ArrayList<>(pb.sb.getTeams())) {
            if (t.getName().length() >= 5 && t.getName().charAt(4) == '_' && !t.getName().equals(tn) && t.hasEntry(target.getName())) {
                t.removeEntry(target.getName());
                if (t.getEntries().isEmpty()) t.unregister();
            }
        }
        Team team = pb.sb.getTeam(tn);
        if (team == null) team = pb.sb.registerNewTeam(tn);
        styleTeam(team, info);
        if (!team.hasEntry(target.getName())) team.addEntry(target.getName());
    }

    // ---------- Entrar / salir ----------
    public void join(Player p) {
        PB pb = new PB();
        boards.put(p.getUniqueId(), pb);
        Ranks.Info mine = Ranks.of(p);
        current.put(p.getUniqueId(), mine);
        for (Player o : Bukkit.getOnlinePlayers()) {
            place(pb, o, current.computeIfAbsent(o.getUniqueId(), k -> Ranks.of(o)));
            if (!o.equals(p)) { PB ob = boards.get(o.getUniqueId()); if (ob != null) place(ob, p, mine); }
        }
        buildSidebar(p, pb);
        p.setScoreboard(pb.sb);
        applyVisibility(p, pb);
    }

    public void quit(Player p) {
        boards.remove(p.getUniqueId());
        current.remove(p.getUniqueId());
        hidden.remove(p.getUniqueId());
        for (PB pb : boards.values()) {
            Team t = pb.sb.getEntryTeam(p.getName());
            if (t != null) { t.removeEntry(p.getName()); if (t.getEntries().isEmpty()) t.unregister(); }
        }
    }

    /** Revisa si alguien cambió de rango (cada pocos segundos) y lo mueve de equipo en todos los scoreboards. */
    public void checkRanks() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Ranks.Info now = Ranks.of(p), old = current.get(p.getUniqueId());
            if (old == null || !old.equals(now)) {
                current.put(p.getUniqueId(), now);
                for (PB pb : boards.values()) place(pb, p, now);
            }
        }
    }

    /** Reaplica estilos (después de /rankstyle o /spaceboard reload) */
    public void refreshStyles() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Ranks.Info i = Ranks.of(p);
            current.put(p.getUniqueId(), i);
            for (PB pb : boards.values()) place(pb, p, i);
        }
    }

    public void rebuildAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            PB pb = boards.get(p.getUniqueId());
            if (pb == null) continue;
            buildSidebar(p, pb);
            applyVisibility(p, pb);
        }
    }

    // ---------- Sidebar ----------
    private void buildSidebar(Player p, PB pb) {
        if (pb.obj != null) pb.obj.unregister();
        for (int i = 0; i < MAX_LINES; i++) { Team t = pb.sb.getTeam("l" + i); if (t != null) t.unregister(); pb.last[i] = null; }
        pb.lastTitle = "";
        var cfg = plugin.getConfig();
        if (!cfg.getBoolean("scoreboard.enabled", true)) { pb.obj = null; pb.lines = 0; return; }
        List<String> lines = cfg.getStringList("scoreboard.lines");
        pb.lines = Math.min(lines.size(), MAX_LINES);
        pb.obj = pb.sb.registerNewObjective("sidebar", "dummy", Component.text(" "));
        hideNumbers(pb.obj);
        for (int i = 0; i < pb.lines; i++) {
            String entry = "\u00a7" + Integer.toHexString(i) + "\u00a7r";
            Team t = pb.sb.registerNewTeam("l" + i);
            t.addEntry(entry);
            pb.obj.getScore(entry).setScore(pb.lines - i);
        }
        update(p);
    }

    private void applyVisibility(Player p, PB pb) {
        if (pb.obj == null) return;
        pb.obj.setDisplaySlot(hidden.contains(p.getUniqueId()) ? null : DisplaySlot.SIDEBAR);
    }

    public boolean toggle(Player p) {
        PB pb = boards.get(p.getUniqueId());
        boolean nowHidden = !hidden.contains(p.getUniqueId());
        if (nowHidden) hidden.add(p.getUniqueId()); else hidden.remove(p.getUniqueId());
        if (pb != null) applyVisibility(p, pb);
        return !nowHidden;
    }

    /** Oculta los números rojos de la derecha (solo existe en versiones nuevas; por reflexión). */
    private static void hideNumbers(Objective obj) {
        try {
            Class<?> nf = Class.forName("io.papermc.paper.scoreboard.numbers.NumberFormat");
            Object blank = nf.getMethod("blank").invoke(null);
            Objective.class.getMethod("numberFormat", nf).invoke(obj, blank);
        } catch (Throwable ignored) { /* versión sin esta función */ }
    }

    private java.time.ZoneId zone() {
        try { return java.time.ZoneId.of(plugin.getConfig().getString("timezone", "America/Santiago")); }
        catch (Exception e) { return java.time.ZoneId.systemDefault(); }
    }

    /** Jugadores conectados con el permiso spaceboard.staff (dáselo a tu staff). */
    private int staffOnline() {
        int n = 0;
        for (Player o : Bukkit.getOnlinePlayers()) if (o.hasPermission("spaceboard.staff")) n++;
        return n;
    }

    private String vars(Player p, String s) {
        Ranks.Info i = current.getOrDefault(p.getUniqueId(), Ranks.NONE);
        String rank = i.name().isEmpty() ? plugin.getConfig().getString("scoreboard.no-rank-text", "Jugador") : i.name();
        var l = p.getLocation();
        s = s.replace("{name}", p.getName()).replace("{rank}", rank)
                .replace("{x}", String.valueOf(l.getBlockX())).replace("{y}", String.valueOf(l.getBlockY())).replace("{z}", String.valueOf(l.getBlockZ()))
                .replace("{hearts}", String.format(Locale.US, "%.1f", p.getHealth() / 2.0))
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size())).replace("{max}", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("{world}", p.getWorld().getName())
                .replace("{ping}", String.valueOf(p.getPing()))
                .replace("{tps}", String.format(Locale.US, "%.1f", Math.min(20.0, Bukkit.getTPS()[0])))
                .replace("{level}", String.valueOf(p.getLevel()))
                .replace("{food}", String.valueOf(p.getFoodLevel()))
                .replace("{gamemode}", p.getGameMode().name().toLowerCase(Locale.ROOT))
                .replace("{kills}", String.valueOf(p.getStatistic(org.bukkit.Statistic.PLAYER_KILLS)))
                .replace("{deaths}", String.valueOf(p.getStatistic(org.bukkit.Statistic.DEATHS)))
                .replace("{staff}", String.valueOf(staffOnline()))
                .replace("{hora}", java.time.ZonedDateTime.now(zone()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")))
                .replace("{fecha}", java.time.ZonedDateTime.now(zone()).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        var vs = plugin.getConfig().getConfigurationSection("variables");
        if (vs != null) for (String k : vs.getKeys(false)) s = s.replace("{" + k + "}", vs.getString(k, ""));
        if (plugin.papi()) s = Papi.set(p, s);
        return s.replaceAll("%[A-Za-z0-9_]+%", "-");   // placeholders sin resolver (plugin no instalado) -> "-"
    }

    /** Actualiza solo las líneas cuyo texto cambió. */
    public void update(Player p) {
        PB pb = boards.get(p.getUniqueId());
        if (pb == null || pb.obj == null) return;
        var cfg = plugin.getConfig();
        String title = vars(p, cfg.getString("scoreboard.title", "SpaceMC"));
        if (!title.equals(pb.lastTitle)) { pb.lastTitle = title; pb.obj.displayName(Text.parse(title)); }
        List<String> lines = cfg.getStringList("scoreboard.lines");
        for (int i = 0; i < pb.lines && i < lines.size(); i++) {
            String s = vars(p, lines.get(i));
            if (s.equals(pb.last[i])) continue;
            pb.last[i] = s;
            Team t = pb.sb.getTeam("l" + i);
            if (t != null) t.prefix(Text.parse(s));
        }
    }

    public void updateAll() { for (Player p : Bukkit.getOnlinePlayers()) update(p); }

    // ---------- Tab (cabecera y pie) ----------
    public void updateTab() {
        var cfg = plugin.getConfig();
        if (!cfg.getBoolean("tab.enabled", true)) return;
        String h = cfg.getString("tab.header", ""), f = cfg.getString("tab.footer", "");
        for (Player p : Bukkit.getOnlinePlayers()) p.sendPlayerListHeaderAndFooter(Text.parse(vars(p, h)), Text.parse(vars(p, f)));
    }

    public Ranks.Info infoOf(Player p) { return current.getOrDefault(p.getUniqueId(), Ranks.NONE); }
}
