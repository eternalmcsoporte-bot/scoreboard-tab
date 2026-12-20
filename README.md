# SpaceSuite — plugins Space*

Un solo proyecto, un .jar por plugin. Compilar: sube esta carpeta a GitHub → Actions → "Compilar plugins" → baja el artefacto **Plugins**.
Ajusta `gradle.properties` según tu servidor (1.21.x → Java 21 · 26.x → Java 25).

## SpaceBoard (tab + scoreboard + chat + rango sobre la cabeza)
- Lee los rangos de **SpaceMod** (peso, prefijo). Mayor peso = más arriba en el tab.
- Prefijo y color del rango arriba de la cabeza, en el tab y en el chat.
- `/rankstyle <rango> prefijo <texto>` acepta degradados: `<gradient:#ff0000:#ffaa00><bold>[ADMIN]</bold></gradient>`.
- `/rankstyle <rango> nombre <color>` (los equipos solo admiten 16 colores: el hex se redondea).
- Scoreboard sin parpadeo (solo cambia el texto que cambió): nombre, rango, clan (%simpleclans_clan_name%), corazones, coordenadas, dinero…
- Colores en el chat por permiso: `spaceboard.chat.color`, `.hex`, `.format`, `.gradient`.
  Dáselos a un rango con SpaceMod: `/colgroup <rango> permiso add spaceboard.chat.gradient`.
- `/sb` activa/desactiva tu scoreboard. `/spaceboard reload`.
