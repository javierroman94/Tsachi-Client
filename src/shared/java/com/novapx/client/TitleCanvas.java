package com.novapx.client;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static com.novapx.client.NovaUi.*;

/**
 * Pantalla de inicio de Nova Client (todas las versiones): barra superior con navegación, notificaciones y cuenta;
 * logo NOVA PX, botón JUGAR, versión de Minecraft y perfil (modo de Nova). Lo de Minecraft pasa por Nav.
 */
public final class TitleCanvas implements Canvas {
    private static final int TOP = 24, BOTTOM = 20;
    private static boolean noticesSeen;

    private final ModuleManager modules;
    private final String version, mcVersion;
    private final long openedAt = System.currentTimeMillis();
    private boolean noticesOpen;
    private List<Notice> cachedNotices;
    private long noticesAt;

    /** Aviso real del estado del cliente (no hay avisos inventados). */
    private static final class Notice {
        final String[] icon; final String title, body; final int color; final Runnable action;
        Notice(String[] icon, String title, String body, int color) { this(icon, title, body, color, null); }
        Notice(String[] icon, String title, String body, int color, Runnable action) {
            this.icon = icon; this.title = title; this.body = body; this.color = color; this.action = action;
        }
    }

    /** Zona clicable de este fotograma. */
    private static final class Hit {
        final Rect r; final String key, tip; final Runnable action;
        Hit(Rect r, String key, String tip, Runnable action) { this.r = r; this.key = key; this.tip = tip; this.action = action; }
    }

    public TitleCanvas(ModuleManager modules) {
        this.modules = modules;
        this.version = modVersion("nova_client");
        this.mcVersion = modVersion("minecraft");
        UpdateCheck.start();
    }

    private static String modVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("").split("\\+")[0];
    }

    @Override public boolean showWorld() { return false; }

    /** Esc no hace nada en la pantalla de inicio (igual que en Minecraft). */
    @Override public void back() {}

    private String profileName() {
        for (Module m : modules.all()) {
            if (m.isEnabled() && m.id.equals("mode_pvp")) return "PvP";
            if (m.isEnabled() && m.id.equals("mode_classic")) return "Clásico";
            if (m.isEnabled() && m.id.equals("mode_perf")) return "Rendimiento";
        }
        return "Personalizado";
    }

    /** Avisos reales: actualización, versión y mods activos, y estado del texture pack Nova. */
    private List<Notice> notices() {
        long now = System.currentTimeMillis();
        if (cachedNotices == null || now - noticesAt > 1000) { cachedNotices = buildNotices(); noticesAt = now; }
        return cachedNotices;
    }

    private List<Notice> buildNotices() {
        List<Notice> out = new ArrayList<>();
        EventFeed.Event ev = EventFeed.get();
        if (ev != null && ev.status.equals("active"))
            out.add(new Notice(I_STAR, "En directo: " + ev.name, "Entra desde TSÁCHI Event Launcher", 0xFFFF5C6C));
        else if (ev != null && ev.status.equals("soon"))
            out.add(new Notice(I_CLOCK, "Pr\u00f3ximo evento: " + ev.name,
                    (ev.startsAt > 0 ? "Empieza " + EventFeed.countdown(ev.startsAt) + " \u00b7 " : "") + "desde el launcher", CYAN));
        String update = UpdateCheck.newerThan(version);
        if (update != null) out.add(new Notice(I_STAR, "TSÁCHI Client v" + update + " disponible", UpdateCheck.RELEASES, 0xFFFFB547));
        int on = 0;
        for (Module m : modules.all()) if (m.isEnabled()) on++;
        out.add(new Notice(I_STAR, "TSÁCHI Client v" + version, on + " de " + modules.all().size() + " mods activos", CYAN));
        boolean enabled = false;
        for (String p : Nav.resourcePacks()) if (p.contains("Nova-Pack")) enabled = true;
        boolean installed = false;
        try (Stream<Path> s = Files.list(FabricLoader.getInstance().getGameDir().resolve("resourcepacks"))) {
            installed = s.anyMatch(p -> p.getFileName().toString().contains("Nova-Pack"));
        } catch (Exception ignored) {}
        if (!FabricLoader.getInstance().isModLoaded("sodium"))
            out.add(new Notice(I_FPS, "M\u00e1s FPS: instala Sodium y m\u00e1s", "Pulsa aqu\u00ed: se instalan con un clic",
                    0xFFFFB547, () -> Nav.openCanvas(new OptimizeCanvas(() -> Nav.openCanvas(new TitleCanvas(modules))))));
        if (enabled) out.add(new Notice(I_CUBE, "Texture pack Nova activo", "Menús y bloques con estilo Nova", BLUE));
        else if (installed) out.add(new Notice(I_CUBE, "Texture pack Nova sin activar", "Opciones → Paquetes de recursos", 0xFFFFB547));
        else out.add(new Notice(I_CUBE, "Descarga el texture pack Nova", "Nova-Pack.zip en las releases de GitHub", BLUE));
        return out;
    }

    @Override
    public void render(Gfx g, int w, int h, int mx, int my, Mouse mouse) {
        try {
            paint(g, w, h, mx, my, mouse);
        } catch (Throwable t) {
            Nav.titleFailed(t);
        }
    }

    private void paint(Gfx g, int w, int h, int mx, int my, Mouse mouse) {
        int cx = w / 2;
        float t = time();
        long now = System.currentTimeMillis();
        float intro = easeOut((now - openedAt) / 700f);
        List<Notice> notices = notices();
        String user = Nav.userName();
        String profile = profileName();

        // ---- Posiciones ----
        int navW = 22, navGap = 4, navX = cx - (3 * navW + 2 * navGap) / 2;
        Rect navHome = new Rect(navX, 3, navW, 18), navMods = new Rect(navX + navW + navGap, 3, navW, 18),
                navOptions = new Rect(navX + 2 * (navW + navGap), 3, navW, 18);
        int accW = Math.min(130, 30 + g.width(user));
        Rect account = new Rect(w - 8 - accW, 3, accW, 18);
        Rect bell = new Rect(account.x - 24, 3, 20, 18);

        int logoPx = Math.max(2, Math.min(5, h / 80));
        while (logoPx > 2 && wordmarkWidth(logoPx) > w - 40) logoPx--;
        int contentH = 7 * logoPx + 13 + 12 + 26 + 6 + 20 + 10 + 16;
        int logoTop = TOP + Math.max(6, (h - TOP - BOTTOM - contentH) / 2);
        int y = logoTop + 7 * logoPx + 13 + 12;
        Rect play = new Rect(cx - 90, y, 180, 26);
        y += 32;
        Rect single = new Rect(cx - 90, y, 87, 20), mods = new Rect(cx + 3, y, 87, 20);
        y += 30;
        String verLabel = "Minecraft " + (mcVersion.isEmpty() ? "?" : mcVersion) + " · Fabric", profLabel = "Perfil: §f" + profile;
        int vw = 26 + g.width(verLabel), pw = 34 + g.width(profLabel);
        int chipsX = cx - (vw + 6 + pw) / 2;
        Rect chipVersion = new Rect(chipsX, y, vw, 16), chipProfile = new Rect(chipsX + vw + 6, y, pw, 16);
        Rect quit = new Rect(6, h - BOTTOM + 2, 24 + g.width("Salir"), 16);
        Rect vanilla = new Rect(quit.x2() + 4, h - BOTTOM + 2, 24 + g.width("Menú de Minecraft"), 16);

        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit(navHome, "home", "Inicio", () -> {}));
        hits.add(new Hit(navMods, "mods", "Mods de Nova", () -> Nav.openMenu(modules)));
        hits.add(new Hit(navOptions, "options", "Opciones", Nav::options));
        hits.add(new Hit(bell, "bell", "Notificaciones", () -> { noticesOpen = !noticesOpen; noticesSeen = true; }));
        hits.add(new Hit(account, "account", "Cuenta: personaliza tu aspecto", Nav::skin));
        hits.add(new Hit(play, "play", null, Nav::multiplayer));
        hits.add(new Hit(single, "single", null, Nav::singleplayer));
        hits.add(new Hit(mods, "modsbtn", null, () -> Nav.openMenu(modules)));
        hits.add(new Hit(chipProfile, "profile", "Cambia de modo en el panel de mods", () -> { MenuPainter.category = "modes"; Nav.openMenu(modules); }));
        hits.add(new Hit(quit, "quit", null, Nav::quit));
        hits.add(new Hit(vanilla, "vanilla", null, Nav::vanillaTitle));

        // ---- Clics ----
        if (mouse.clicked) {
            if (noticesOpen) {
                // Con el panel de avisos abierto: un aviso con acción la ejecuta; la campana o un clic fuera lo cierran.
                noticesOpen = false;
                Rect[] rects = noticeRects(w, bell, notices.size());
                for (int i = 0; i < rects.length; i++) {
                    if (rects[i].in(mx, my) && notices.get(i).action != null) { notices.get(i).action.run(); return; }
                }
            } else {
                for (Hit hi : hits) if (hi.r.in(mx, my)) { hi.action.run(); return; }
            }
        }

        // ---- Dibujo ----
        vgrad(g, 0, 0, w, h, 0x40101318, 0xA8101318);

        g.fill(0, 0, w, TOP, 0xB0101318);
        g.fill(0, TOP - 1, w, TOP, LINE);
        accentLine(g, 0, TOP - 1, Math.round(w * intro), 0.7f);
        mark(g, 8, 3, 2, (float) Math.sin(t * 2.2) * 0.5f + 0.5f);
        g.text("§lTSÁCHI", 32, 4, WHITE);
        g.text("v" + version, 32, 14, MUTED);

        navButton(g, navHome, I_HOME, "home", true, mx, my);
        navButton(g, navMods, I_GRID, "mods", false, mx, my);
        navButton(g, navOptions, I_GEAR, "options", false, mx, my);

        float hb = hover("bell", bell, mx, my);
        if (noticesOpen) hb = 1;
        round(g, bell.x, bell.y, bell.x2(), bell.y2(), alpha(GLASS_HOVER, hb));
        icon(g, I_BELL, bell.x + 6, bell.y + 5, 1, mix(MUTED, WHITE, hb));
        boolean update = UpdateCheck.newerThan(version) != null;
        if (!noticesSeen || update) {
            int bx = bell.x2() - 8, by = bell.y - 1;
            round(g, bx - 1, by - 1, bx + 10, by + 11, BLACK);
            round(g, bx, by, bx + 9, by + 10, update ? 0xFFFFB547 : CYAN);
            g.plain(String.valueOf(notices.size()), bx + 2, by + 1, BLACK);
        }

        float ha = hover("account", account, mx, my);
        glass(g, account.x, account.y, account.x2(), account.y2(), ha);
        roundGrad(g, account.x + 3, account.y + 3, account.x + 15, account.y + 15, BLUE, CYAN);
        g.centered(user.isEmpty() ? "?" : user.substring(0, 1).toUpperCase(), account.x + 9, account.y + 5, WHITE);
        g.text(fit(g, user, account.w - 24), account.x + 19, account.y + 5, WHITE);

        // Con los avisos abiertos el centro no se dibuja: Minecraft pinta el texto después de los rectángulos,
        // así que se vería a través del panel de avisos.
        if (!noticesOpen) {
            paintEventPill(g, cx, logoTop, mx, my, mouse);

            int drop = Math.round((1 - intro) * -10);
            int lw = wordmarkWidth(logoPx);
            wordmark(g, cx - lw / 2, logoTop + drop, logoPx, ((t % 4f) / 4f) * 1.6f - 0.3f);
            textCentered(g, "§bC L I E N T", cx, logoTop + 7 * logoPx + 5 + drop, CYAN);

            int rise = Math.round((1 - easeOut((now - openedAt - 120) / 700f)) * 8);
            float hp = hover("play", play, mx, my);
            int py = play.y + rise;
            glow(g, play.x, py, play.x2(), py + play.h, 0.35f + 0.65f * hp);
            roundGrad(g, play.x, py, play.x2(), py + play.h, mix(BLUE, 0xFF4FAEFF, hp), mix(CYAN, 0xFF7CEBFF, hp));
            int band = play.x + Math.round(((t % 3f) / 3f) * (play.w + 40)) - 20;
            for (int i = 0; i < 10; i++) {
                int bx = band + i;
                if (bx > play.x + 2 && bx < play.x2() - 2) g.fill(bx, py + 2, bx + 1, py + play.h - 2, alpha(WHITE, 0.16f * (1 - Math.abs(i - 5) / 5f)));
            }
            g.fill(play.x + 2, py + 1, play.x2() - 2, py + 2, 0x40FFFFFF);
            String jugar = "§lJUGAR";
            int jw = g.width(jugar) + 13;
            icon(g, I_PLAY, cx - jw / 2, py + 9, 1, WHITE);
            g.text(jugar, cx - jw / 2 + 13, py + 9, WHITE);

            secondary(g, single, I_WORLD, "Un jugador", "single", rise, mx, my);
            secondary(g, mods, I_GRID, "Mods", "modsbtn", rise, mx, my);

            glass(g, chipVersion.x, chipVersion.y + rise, chipVersion.x2(), chipVersion.y2() + rise, 0);
            icon(g, I_CUBE, chipVersion.x + 5, chipVersion.y + 4 + rise, 1, CYAN);
            g.text(verLabel, chipVersion.x + 18, chipVersion.y + 4 + rise, MUTED);
            float hpr = hover("profile", chipProfile, mx, my);
            glass(g, chipProfile.x, chipProfile.y + rise, chipProfile.x2(), chipProfile.y2() + rise, hpr);
            icon(g, "PvP".equals(profile) ? I_SWORD : "Rendimiento".equals(profile) ? I_BOLT : ("Personalizado".equals(profile) ? I_STAR : I_HOME),
                    chipProfile.x + 5, chipProfile.y + 4 + rise, 1, mix(BLUE, CYAN, hpr));
            g.text(profLabel, chipProfile.x + 18, chipProfile.y + 4 + rise, MUTED);
            g.text("▾", chipProfile.x2() - 11, chipProfile.y + 4 + rise, mix(MUTED, WHITE, hpr));

        }

        g.fill(0, h - BOTTOM, w, h, 0x90101318);
        g.fill(0, h - BOTTOM, w, h - BOTTOM + 1, LINE);
        smallButton(g, quit, I_POWER, "Salir", "quit", mx, my);
        smallButton(g, vanilla, I_BACK, "Menú de Minecraft", "vanilla", mx, my);
        String legal = "No afiliado con Mojang ni Microsoft.";
        if (vanilla.x2() + 8 + g.width(legal) < w - 6) g.text(legal, w - g.width(legal) - 8, h - 14, DIM);

        // Ayudas al pasar el ratón.
        if (!noticesOpen) {
            for (Hit hi : hits) {
                if (hi.tip == null || !hi.r.in(mx, my)) continue;
                int tw = g.width(hi.tip) + 10;
                int below = hi.r.y2() + 4;
                int tx = Math.max(4, Math.min(w - tw - 4, hi.r.x + hi.r.w / 2 - tw / 2));
                glass(g, tx, below, tx + tw, below + 14, 0);
                g.text(hi.tip, tx + 5, below + 3, WHITE);
            }
        }

        if (noticesOpen) paintNotices(g, w, bell, notices);
    }

    /** «EN DIRECTO · nombre» o «PRÓXIMO EVENTO · nombre · en 2 h» encima del logo; un clic abre los avisos. */
    private void paintEventPill(Gfx g, int cx, int logoTop, int mx, int my, Mouse mouse) {
        EventFeed.Event ev = EventFeed.get();
        if (ev == null || ev.status.equals("ended") || logoTop - TOP < 24) return;
        boolean live = ev.status.equals("active");
        String label = (live ? "\u00a7lEN DIRECTO" : "\u00a7lPR\u00d3XIMO EVENTO") + "\u00a7r \u00b7 " + ev.name
                + (!live && ev.startsAt > 0 ? " \u00b7 " + EventFeed.countdown(ev.startsAt) : "");
        int w = Math.min(g.width(label) + 22, 360), x = cx - w / 2, y = logoTop - 20;
        Rect r = new Rect(x, y, w, 14);
        float hv = hover("event", r, mx, my);
        glass(g, r.x, r.y, r.x2(), r.y2(), hv);
        float pulse = (float) Math.sin(time() * 4) * 0.5f + 0.5f;
        int dot = live ? mix(0xFFFF5C6C, 0xFFFFB0B8, pulse) : mix(BLUE, CYAN, pulse);
        round(g, x + 5, y + 4, x + 11, y + 10, dot);
        g.text(fit(g, label, w - 20), x + 15, y + 3, WHITE);
        if (mouse.clicked && r.in(mx, my) && !noticesOpen) { noticesOpen = true; noticesSeen = true; mouse.clicked = false; }
    }

    private float hover(String key, Rect r, int mx, int my) { return anim("title." + key, r.in(mx, my) && !noticesOpen); }

    private void navButton(Gfx g, Rect r, String[] ic, String key, boolean active, int mx, int my) {
        float hv = hover(key, r, mx, my);
        if (active) round(g, r.x, r.y, r.x2(), r.y2(), alpha(BLUE, 0.30f));
        else round(g, r.x, r.y, r.x2(), r.y2(), alpha(GLASS_HOVER, hv));
        icon(g, ic, r.x + (r.w - 9) / 2, r.y + 4, 1, active ? WHITE : mix(MUTED, WHITE, hv));
        if (active) g.fill(r.x + 5, TOP - 2, r.x2() - 5, TOP - 1, CYAN);
    }

    private void secondary(Gfx g, Rect r, String[] ic, String label, String key, int rise, int mx, int my) {
        float hv = hover(key, r, mx, my);
        int y = r.y + rise;
        glass(g, r.x, y, r.x2(), y + r.h, hv);
        int lw = g.width(label) + 13, x = r.x + (r.w - lw) / 2;
        icon(g, ic, x, y + 6, 1, mix(CYAN, WHITE, hv));
        g.text(label, x + 13, y + 6, WHITE);
    }

    private void smallButton(Gfx g, Rect r, String[] ic, String label, String key, int mx, int my) {
        float hv = hover(key, r, mx, my);
        round(g, r.x, r.y, r.x2(), r.y2(), alpha(GLASS_HOVER, hv));
        icon(g, ic, r.x + 4, r.y + 4, 1, mix(MUTED, CYAN, hv));
        g.text(label, r.x + 17, r.y + 4, mix(MUTED, WHITE, hv));
    }

    /** Zona de cada aviso del panel (para saber cuál se pulsa). */
    private static Rect[] noticeRects(int w, Rect bell, int n) {
        int pw = Math.min(210, w - 16);
        int x2 = Math.min(w - 8, bell.x2() + 40), x1 = x2 - pw, y = TOP + 4 + 18;
        Rect[] r = new Rect[n];
        for (int i = 0; i < n; i++) r[i] = new Rect(x1 + 4, y + i * 30, pw - 8, 27);
        return r;
    }

    private static void paintNotices(Gfx g, int w, Rect bell, List<Notice> notices) {
        int pw = Math.min(210, w - 16);
        int x2 = Math.min(w - 8, bell.x2() + 40), x1 = x2 - pw, y = TOP + 4;
        int ph = 18 + notices.size() * 30 + 4;
        round(g, x1, y, x2, y + ph, 0xF2101318);
        outline(g, x1, y, x2, y + ph, alpha(BLUE, 0.6f));
        accentLine(g, x1 + 2, y, x2 - 2, 0.9f);
        g.text("§lNotificaciones", x1 + 8, y + 6, WHITE);
        int iy = y + 18;
        for (Notice n : notices) {
            round(g, x1 + 4, iy, x2 - 4, iy + 27, 0x10FFFFFF);
            g.fill(x1 + 4, iy + 3, x1 + 6, iy + 24, n.color);
            icon(g, n.icon, x1 + 11, iy + 9, 1, n.color);
            g.text(fit(g, n.title, pw - 36), x1 + 26, iy + 4, WHITE);
            g.text(fit(g, n.body, pw - 36), x1 + 26, iy + 15, MUTED);
            iy += 30;
        }
    }
}
