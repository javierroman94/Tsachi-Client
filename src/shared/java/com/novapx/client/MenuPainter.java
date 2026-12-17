package com.novapx.client;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToIntFunction;

import static com.novapx.client.NovaUi.*;

/**
 * Panel de mods de Nova Client (igual en todas las versiones; solo cambia la pantalla que lo contiene):
 * barra NOVA PX, pestañas de categoría, buscador y cuadrícula de tarjetas con su estado ACTIVADO / DESACTIVADO.
 * Cada pantalla coloca sus botones (invisibles) donde dice layout() y llama a draw() para el aspecto.
 */
public final class MenuPainter {
    /** Pestaña y búsqueda elegidas; se recuerdan al volver a abrir el menú (por ejemplo al cambiar de modo). */
    public static String category = "all";
    public static String query = "";

    private static final String[] TAB_IDS = {"all", "on", "modes", "hud", "visual", "camera", "perf", "player", "util"};
    private static final String[] TAB_NAMES = {"Todos", "Activos", "Modos", "HUD", "Visual", "Cámara", "Rendimiento", "Jugador", "Utilidades"};
    /** Nombres cortos para cuando las pestañas no caben (pantallas pequeñas). */
    private static final String[] TAB_SHORT = {"Todos", "Activos", "Modos", "HUD", "Visual", "Cámara", "Rend.", "Jugador", "Útiles"};

    private MenuPainter() {}

    /** Posiciones de todo el panel para el tamaño de pantalla actual. */
    public static final class Layout {
        public Rect panel, close, options, hud, search, grid;
        public final List<String> tabIds = new ArrayList<>();
        public final List<String> tabNames = new ArrayList<>();
        public final List<Rect> tabs = new ArrayList<>();
        /** Una tarjeta por módulo (mismo orden que modules.all()); null si el filtro la oculta. */
        public Rect[] cards;
        /** Engranaje de ajustes de cada tarjeta; null si el módulo no tiene ajustes o está oculto. */
        public Rect[] gears;
        public int cardW, cardH, shown;
    }

    /** Categoría de cada módulo (la pestaña HUD aparte reúne a todos los que dibujan en pantalla). */
    static String categoryOf(String id) {
        switch (id) {
            case "mode_pvp": case "mode_classic": case "mode_perf": return "modes";
            case "armor": case "potions": case "keystrokes": case "smooth_anim": return "visual";
            case "zoom": return "camera";
            case "fps": case "frametime": case "memory": return "perf";
            case "autosprint": case "coords": case "cps": case "biome": return "player";
            case "clock": case "ping": case "server": return "util";
            default: return "other";
        }
    }

    /** true si el módulo aparece en esa pestaña. */
    static boolean inTab(Module m, String tab) {
        if (tab.equals("hud")) return m.hasHud();
        return categoryOf(m.id).equals(tab);
    }

    private static String plain(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    /** true si el módulo tiene algo que ajustar (opciones propias o posición en el HUD). */
    public static boolean hasSettings(Module m) { return !m.settings().isEmpty() || m.hasHud() || m.actionLabel() != null; }

    /** true si el módulo pasa la pestaña y la búsqueda actuales. */
    public static boolean matches(Module m) {
        if (category.equals("on") && !m.isEnabled()) return false;
        if (!category.equals("all") && !category.equals("on") && !inTab(m, category)) return false;
        String q = plain(query.trim());
        return q.isEmpty() || plain(m.name).contains(q) || plain(m.description).contains(q);
    }

    /** «textWidth» mide el texto con la fuente del juego (cada versión la llama distinto). */
    public static Layout layout(ModuleManager modules, int sw, int sh, ToIntFunction<String> textWidth) {
        Layout L = new Layout();
        List<Module> all = modules.all();
        int W = Math.min(sw - 16, 480), H = Math.min(sh - 12, 310);
        int x = (sw - W) / 2, y = (sh - H) / 2;
        L.panel = new Rect(x, y, W, H);
        L.close = new Rect(x + W - 22, y + 5, 16, 16);
        L.options = new Rect(x + W - 41, y + 5, 16, 16);
        L.hud = new Rect(L.options.x - 4 - (textWidth.applyAsInt("Editar HUD") + 18), y + 5, textWidth.applyAsInt("Editar HUD") + 18, 16);

        // Pestañas: solo las categorías que tienen algún módulo en esta versión.
        int tx = x + 10, ty = y + 32;
        // Si las pestañas no caben junto al buscador (pantallas pequeñas), primero se acorta el relleno y, si aún no caben,
        // se usan nombres cortos.
        String[] names = TAB_NAMES;
        int pad = 12;
        for (int attempt = 0; attempt < 2; attempt++) {
            boolean fits = false;
            for (pad = 12; pad >= 4; pad -= 2) {
                int total = 0;
                for (int i = 0; i < TAB_IDS.length; i++) {
                    boolean any = TAB_IDS[i].equals("all") || TAB_IDS[i].equals("on");
                    for (Module m : all) if (inTab(m, TAB_IDS[i])) any = true;
                    if (any) total += textWidth.applyAsInt(names[i]) + pad + 2;
                }
                if (10 + total + 6 <= W - 10 - 70) { fits = true; break; }
            }
            if (fits) break;
            names = TAB_SHORT;
            pad = 4;
        }
        for (int i = 0; i < TAB_IDS.length; i++) {
            String id = TAB_IDS[i];
            boolean any = id.equals("all") || id.equals("on");
            for (Module m : all) if (inTab(m, id)) any = true;
            if (!any) continue;
            int w = textWidth.applyAsInt(names[i]) + pad;
            L.tabIds.add(id);
            L.tabNames.add(names[i]);
            L.tabs.add(new Rect(tx, ty, w, 15));
            tx += w + 2;
        }
        if (!L.tabIds.contains(category)) category = "all";
        int searchW = Math.max(60, Math.min(130, x + W - 10 - (tx + 6)));
        L.search = new Rect(x + W - 10 - searchW, ty, searchW, 15);

        // Cuadrícula: de 3 a 6 columnas, las que dejen las tarjetas más cómodas; el tamaño no cambia al filtrar.
        int gx = x + 10, gy = y + 54, gw = W - 20, gh = H - 54 - 20;
        int n = Math.max(1, all.size());
        int gap = 6, cols = 3;
        float best = -1e9f;
        boolean anyFits = false;
        for (int c = 3; c <= 6; c++) {
            int r = (n + c - 1) / c;
            boolean fits = r * 28 + (r - 1) * gap <= gh; // las tarjetas no bajan de 28 de alto
            if (anyFits && !fits) continue;
            int ch = Math.min(64, (gh - (r - 1) * gap) / r), cw = (gw - (c - 1) * gap) / c;
            float score = Math.min(ch, cw / 2.4f) - (r * c - n) * 0.5f; // poca penalización por huecos vacíos
            if (cw < 96) score -= (96 - cw) * 0.3f; // que los nombres se lean enteros
            if ((fits && !anyFits) || score > best) { best = score; cols = c; }
            if (fits) anyFits = true;
        }
        int rows = (n + cols - 1) / cols;
        L.cardW = (gw - (cols - 1) * gap) / cols;
        L.cardH = Math.max(28, Math.min(64, (gh - (rows - 1) * gap) / rows));
        int blockH = rows * L.cardH + (rows - 1) * gap;
        gy += Math.max(0, (gh - blockH) / 2);
        L.grid = new Rect(gx, gy, gw, blockH);
        L.cards = new Rect[all.size()];
        L.gears = new Rect[all.size()];
        int k = 0;
        for (int i = 0; i < all.size(); i++) {
            if (!matches(all.get(i))) continue;
            int c = k % cols, r = k / cols;
            L.cards[i] = new Rect(gx + c * (L.cardW + gap), gy + r * (L.cardH + gap), L.cardW, L.cardH);
            if (hasSettings(all.get(i))) L.gears[i] = new Rect(L.cards[i].x2() - 15, L.cards[i].y + 3, 12, 12);
            k++;
        }
        L.shown = k;
        return L;
    }

    /** Dibuja el panel completo. «openedAt» (ms) sirve para la animación de entrada de las tarjetas. */
    public static void draw(Gfx g, ModuleManager modules, Layout L, String version, int sw, int sh,
                            int mx, int my, boolean searchFocused, long openedAt) {
        long now = System.currentTimeMillis();
        g.fill(0, 0, sw, sh, 0x78000000);
        Rect p = L.panel;
        round(g, p.x, p.y, p.x2(), p.y2(), 0xE6101318);
        outline(g, p.x, p.y, p.x2(), p.y2(), LINE);
        accentLine(g, p.x + 2, p.y, p.x2() - 2, 0.95f);

        // Barra superior con la identidad NOVA PX.
        mark(g, p.x + 10, p.y + 8, 1, (float) Math.sin(time() * 2.2) * 0.5f + 0.5f);
        String brand = "§lTSÁCHI";
        g.text(brand, p.x + 24, p.y + 9, WHITE);
        int pillX = p.x + 24 + g.width(brand) + 6;
        round(g, pillX, p.y + 7, pillX + g.width("MODS") + 8, p.y + 19, alpha(BLUE, 0.28f));
        outline(g, pillX, p.y + 7, pillX + g.width("MODS") + 8, p.y + 19, alpha(BLUE, 0.9f));
        g.text("MODS", pillX + 4, p.y + 9, CYAN);
        if (!version.isEmpty()) g.text("v" + version, pillX + g.width("MODS") + 14, p.y + 9, DIM);
        float hh = anim("menu.hud", L.hud.in(mx, my));
        glass(g, L.hud.x, L.hud.y, L.hud.x2(), L.hud.y2(), hh);
        icon(g, I_MOVE, L.hud.x + 4, L.hud.y + 4, 1, mix(CYAN, WHITE, hh));
        g.text("Editar HUD", L.hud.x + 15, L.hud.y + 4, mix(MUTED, WHITE, hh));
        iconButton(g, L.options, I_GEAR, "menu.options", mx, my);
        iconButton(g, L.close, I_CLOSE, "menu.close", mx, my);
        g.fill(p.x + 1, p.y + 26, p.x2() - 1, p.y + 27, LINE);

        // Pestañas.
        for (int i = 0; i < L.tabs.size(); i++) {
            Rect t = L.tabs.get(i);
            boolean active = L.tabIds.get(i).equals(category);
            float hv = anim("menu.tab." + L.tabIds.get(i), t.in(mx, my) && !active);
            float on = anim("menu.tabon." + L.tabIds.get(i), active);
            round(g, t.x, t.y, t.x2(), t.y2(), mix(alpha(GLASS_HOVER, hv), BLUE, on));
            textCentered(g, L.tabNames.get(i), t.x + t.w / 2, t.y + 4, mix(mix(MUTED, WHITE, hv), WHITE, on));
        }

        // Buscador (el texto lo escribe el campo de Minecraft encima).
        Rect s = L.search;
        float sf = anim("menu.search", searchFocused);
        round(g, s.x, s.y, s.x2(), s.y2(), mix(GLASS, GLASS_HOVER, Math.max(sf, s.in(mx, my) ? 0.5f : 0)));
        outline(g, s.x, s.y, s.x2(), s.y2(), mix(LINE, CYAN, sf));
        icon(g, I_SEARCH, s.x + 5, s.y + 3, 1, mix(DIM, CYAN, sf));
        if (query.isEmpty() && !searchFocused) g.text(fit(g, "Buscar mods…", s.w - 22), s.x + 17, s.y + 4, DIM);

        // Tarjetas.
        List<Module> all = modules.all();
        Module hovered = null, hoveredGear = null;
        int k = 0;
        for (int i = 0; i < all.size(); i++) {
            Rect r = L.cards[i];
            if (r == null) continue;
            Module m = all.get(i);
            boolean over = r.in(mx, my);
            if (over) hovered = m;
            float in = easeOut((now - openedAt - k * 30L) / 260f);
            card(g, m, r, anim("menu.card." + m.id, over), anim("menu.on." + m.id, m.isEnabled()), in);
            Rect gr = L.gears[i];
            if (gr != null && in > 0.6f) {
                boolean og = gr.in(mx, my);
                if (og) hoveredGear = m;
                float hg = anim("menu.gear." + m.id, og);
                if (hg > 0.01f) round(g, gr.x - 1, gr.y - 1, gr.x2() + 1, gr.y2() + 1, alpha(BLUE, 0.35f * hg));
                icon(g, I_GEAR, gr.x + 1, gr.y + 1, 1, mix(over ? MUTED : DIM, WHITE, hg));
            }
            k++;
        }
        if (L.shown == 0) {
            String q = query.trim();
            textCentered(g, q.isEmpty() ? "No hay mods activos en esta pestaña." : "Ningún mod coincide con «" + q + "».",
                    p.x + p.w / 2, L.grid.y + L.grid.h / 2 - 4, MUTED);
        }

        // Pie: descripción del mod señalado o la ayuda.
        g.fill(p.x + 1, p.y2() - 18, p.x2() - 1, p.y2() - 17, LINE);
        String foot;
        if (hoveredGear != null) foot = "Ajustes de " + cardName(hoveredGear);
        else if (hovered != null) foot = hovered.description;
        else {
            int on = 0;
            for (Module m : all) if (m.isEnabled()) on++;
            foot = "§7Shift derecho para abrir y cerrar  ·  §b" + on + "§7 de " + all.size() + " activos";
        }
        textCentered(g, fit(g, foot, p.w - 20), p.x + p.w / 2, p.y2() - 12, hovered != null ? WHITE : MUTED);
    }

    /** Nombre sin el símbolo inicial (la tarjeta ya lleva su icono). */
    private static String cardName(Module m) { return m.name.replaceFirst("^[^\\p{L}\\p{N}]+\\s*", ""); }

    /** Nombre del módulo que cabe en la tarjeta: el completo si hay sitio y, si no, uno corto. */
    private static String fitName(Gfx g, Module m, int room) {
        String full = cardName(m);
        if (g.width(full) <= room) return full;
        String sh;
        switch (m.id) {
            case "mode_pvp": sh = "PvP"; break;
            case "mode_classic": sh = "Clásico"; break;
            case "mode_perf": sh = "Rendim."; break;
            case "coords": sh = "Coords"; break;
            case "frametime": sh = "Tiempos"; break;
            case "server": sh = "Servidor"; break;
            case "autosprint": sh = "Sprint"; break;
            case "smooth_anim": sh = "Anim."; break;
            case "keystrokes": sh = "Teclas"; break;
            case "zoom": sh = "Zoom"; break;
            default: sh = full;
        }
        return fit(g, sh, room);
    }

    private static void iconButton(Gfx g, Rect r, String[] ic, String key, int mx, int my) {
        float hv = anim(key, r.in(mx, my));
        round(g, r.x, r.y, r.x2(), r.y2(), alpha(GLASS_HOVER, hv));
        if (hv > 0.01f) outline(g, r.x, r.y, r.x2(), r.y2(), alpha(BLUE, hv * 0.8f));
        icon(g, ic, r.x + (r.w - 9) / 2, r.y + (r.h - 9) / 2, 1, mix(MUTED, WHITE, hv));
    }

    /** Tarjeta de un mod: icono, nombre y estado. hv = ratón encima, on = encendido, in = animación de entrada (0..1). */
    private static void card(Gfx g, Module m, Rect r, float hv, float on, float in) {
        if (in <= 0.02f) return;
        int x1 = r.x, y1 = r.y, x2 = r.x2(), y2 = r.y2();
        round(g, x1, y1, x2, y2, alpha(mix(GLASS, GLASS_HOVER, hv), in));
        outline(g, x1, y1, x2, y2, alpha(mix(LINE, alpha(BLUE, 0.9f), Math.max(hv, on * 0.45f)), in));
        if (on > 0.01f) g.fill(x1 + 2, y1 + 1, x2 - 2, y1 + 2, alpha(CYAN, 0.55f * on * in));
        if (in < 0.6f) return; // el contenido aparece cuando la tarjeta ya está casi entera

        // Estado (pastilla abajo).
        int py1 = y2 - 15, py2 = y2 - 4;
        int pw = x2 - x1 - 8;
        round(g, x1 + 4, py1, x2 - 4, py2, OFF);
        if (on > 0.01f) {
            int c1 = alpha(BLUE, on), c2 = alpha(CYAN, on);
            roundGrad(g, x1 + 4, py1, x2 - 4, py2, c1, c2);
        }
        boolean wide = g.width("DESACTIVADO") + 8 <= pw;
        String state = m.isEnabled() ? (wide ? "ACTIVADO" : "ON") : (wide ? "DESACTIVADO" : "OFF");
        textCentered(g, state, (x1 + x2) / 2, py1 + 2, m.isEnabled() ? WHITE : MUTED);

        // Icono y nombre, centrados en el espacio de arriba. Si la tarjeta es baja, el icono va pequeño junto al nombre.
        int areaTop = y1 + 3, areaBot = py1 - 1;
        int px = (areaBot - areaTop) >= 34 ? 2 : 1;
        boolean iconAbove = (areaBot - areaTop) >= 22;
        int cx = (x1 + x2) / 2;
        int ic = mix(mix(DIM, CYAN, on), WHITE, hv * 0.35f);
        int nameColor = mix(MUTED, WHITE, Math.max(on, hv));
        // Con el icono arriba, el nombre va debajo del engranaje y puede usar todo el ancho; en una sola línea se deja sitio a ambos lados.
        int room = x2 - x1 - 8 - (!iconAbove && hasSettings(m) ? 28 : 0);
        if (iconAbove) {
            int total = 9 * px + 4 + 8;
            int ty = areaTop + Math.max(0, (areaBot - areaTop - total) / 2);
            icon(g, moduleIcon(m.id), cx - 9 * px / 2, ty, px, ic);
            textCentered(g, fitName(g, m, room), cx, ty + 9 * px + 4, nameColor);
        } else {
            // Una sola línea: icono y nombre a la izquierda (el engranaje va a la derecha) o centrados si no hay engranaje.
            boolean gear = hasSettings(m);
            String name = fitName(g, m, x2 - x1 - 8 - 13 - (gear ? 14 : 0));
            int lw = 13 + g.width(name), lx = gear ? x1 + 5 : cx - lw / 2;
            int ty = areaTop + Math.max(0, (areaBot - areaTop - 9) / 2);
            icon(g, moduleIcon(m.id), lx, ty, 1, ic);
            g.text(name, lx + 13, ty + 1, nameColor);
        }
    }
}
