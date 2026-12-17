package com.novapx.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Instala con un clic los mods de optimización más usados (Sodium, Lithium, FerriteCore, ModernFix, Entity Culling,
 * ImmediatelyFast, C2ME, Not Enough Crashes y Log Cleaner) desde Modrinth, la versión que corresponde a tu Minecraft. Cada archivo se comprueba contra la
 * huella SHA-512 que publica Modrinth, solo se acepta la descarga desde cdn.modrinth.com y el juego se reinicia a mano
 * después. Todo va en segundo plano; si no hay conexión, se muestra el error y no se instala nada.
 */
public final class Optimizer {
    public enum State { CHECKING, MISSING, INSTALLED, RESTART, UNAVAILABLE, WORKING, ERROR }

    /** Un mod de la lista, con su estado actual (se lee desde la pantalla; lo cambian hilos de fondo). */
    public static final class Item {
        public final String slug, name, why, modId, filePrefix;
        /** true = solo versiones estables (nada de alpha o beta); si no hay, se muestra «No disponible». */
        public final boolean stableOnly;
        public volatile State state = State.CHECKING;
        public volatile String detail = "";
        volatile String url, filename, sha512;
        volatile long size;

        Item(String slug, String name, String why, String modId, String filePrefix) { this(slug, name, why, modId, filePrefix, false); }

        Item(String slug, String name, String why, String modId, String filePrefix, boolean stableOnly) {
            this.slug = slug; this.name = name; this.why = why; this.modId = modId; this.filePrefix = filePrefix;
            this.stableOnly = stableOnly;
        }
    }

    private static final List<Item> ITEMS = Collections.unmodifiableList(java.util.Arrays.asList(
            new Item("sodium", "Sodium", "Motor de render más eficiente", "sodium", "sodium"),
            new Item("lithium", "Lithium", "Optimiza la lógica del juego", "lithium", "lithium"),
            new Item("ferrite-core", "FerriteCore", "Menos uso de memoria RAM", "ferritecore", "ferritecore"),
            new Item("modernfix", "ModernFix", "Arranque rápido y menos tirones", "modernfix", "modernfix"),
            new Item("entityculling", "Entity Culling", "No dibuja lo que no se ve", "entityculling", "entityculling"),
            new Item("immediatelyfast", "ImmediatelyFast", "Interfaz y texto más rápidos", "immediatelyfast", "immediatelyfast"),
            new Item("c2me-fabric", "C2ME", "Genera y carga chunks en paralelo", "c2me", "c2me", true),
            new Item("notenoughcrashes", "Not Enough Crashes", "Si falla un mod, el juego no se cierra", "notenoughcrashes", "notenoughcrashes", true),
            new Item("log-cleaner", "Log Cleaner", "Registros más cortos y limpios", "logcleaner", "logcleaner", true)));

    private static final String API = "https://api.modrinth.com/v2";
    private static final String CDN = "https://cdn.modrinth.com/";
    private static final Pattern FILE = Pattern.compile("^[A-Za-z0-9._+-]{1,120}\\.jar$");
    private static final long MAX_BYTES = 40L * 1024 * 1024;

    private static volatile boolean busy;
    private static volatile String message = "";
    private static volatile boolean checked;

    private Optimizer() {}

    public static List<Item> items() { return ITEMS; }
    public static boolean busy() { return busy; }
    public static String message() { return message; }

    /** Cuántos mods se pueden instalar ahora. */
    public static int missing() {
        int n = 0;
        for (Item i : ITEMS) if (i.state == State.MISSING) n++;
        return n;
    }

    public static boolean anyRestart() {
        for (Item i : ITEMS) if (i.state == State.RESTART) return true;
        return false;
    }

    /** true si falta Sodium (el mod de render más usado) y se puede instalar para esta versión. */
    public static boolean sodiumMissing() { return !FabricLoader.getInstance().isModLoaded("sodium"); }

    private static String minecraftVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    private static Path modsDir() { return FabricLoader.getInstance().getGameDir().resolve("mods"); }

    private static boolean jarPresent(Item it) {
        try (Stream<Path> s = Files.list(modsDir())) {
            return s.anyMatch(p -> {
                String n = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                return n.startsWith(it.filePrefix) && n.endsWith(".jar");
            });
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- Comprobar ----------

    /** Mira qué hay instalado y qué versión existe en Modrinth para este Minecraft (en segundo plano). */
    public static void check() {
        if (busy) return;
        busy = true;
        message = "Comprobando Modrinth…";
        for (Item i : ITEMS) { i.state = State.CHECKING; i.detail = ""; }
        Thread t = new Thread(() -> {
            try {
                boolean offline = false;
                for (Item it : ITEMS) {
                    if (FabricLoader.getInstance().isModLoaded(it.modId)) { it.state = State.INSTALLED; continue; }
                    if (jarPresent(it)) { it.state = State.RESTART; continue; }
                    if (offline) { it.state = State.ERROR; it.detail = "Sin conexión"; continue; }
                    try {
                        resolve(it);
                    } catch (java.io.IOException e) {
                        offline = true;
                        it.state = State.ERROR;
                        it.detail = "Sin conexión";
                    }
                }
                message = offline ? "No se pudo conectar con Modrinth." : "";
            } catch (Throwable e) {
                message = "Error al comprobar: " + e.getMessage();
            } finally {
                checked = true;
                busy = false;
            }
        }, "TSÁCHI Client optimizer check");
        t.setDaemon(true);
        t.start();
    }

    /** Pide la primera comprobación solo una vez por sesión. */
    public static void checkOnce() { if (!checked && !busy) check(); }

    private static String get(String url) throws java.io.IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent", "Tsachi-Client");
        if (c.getResponseCode() != 200) throw new java.io.IOException("HTTP " + c.getResponseCode());
        try (InputStream in = c.getInputStream()) {
            return new String(readAll(in, 2L * 1024 * 1024), StandardCharsets.UTF_8);
        }
    }

    private static byte[] readAll(InputStream in, long max) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > max) throw new java.io.IOException("Archivo demasiado grande");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    /** Busca en Modrinth la versión estable más reciente para este Minecraft y Fabric. */
    private static void resolve(Item it) throws java.io.IOException {
        String mc = minecraftVersion();
        String q = "?loaders=" + URLEncoder.encode("[\"fabric\"]", "UTF-8") + "&game_versions=" + URLEncoder.encode("[\"" + mc + "\"]", "UTF-8");
        JsonArray versions = new JsonParser().parse(get(API + "/project/" + it.slug + "/version" + q)).getAsJsonArray();
        JsonObject pick = null;
        for (JsonElement e : versions) {
            JsonObject v = e.getAsJsonObject();
            if (v.has("version_type") && "release".equals(v.get("version_type").getAsString())) { pick = v; break; }
        }
        if (pick == null && !it.stableOnly && versions.size() > 0) pick = versions.get(0).getAsJsonObject();
        if (pick == null) { it.state = State.UNAVAILABLE; it.detail = "No existe para " + mc; return; }
        JsonObject file = null;
        for (JsonElement e : pick.getAsJsonArray("files")) {
            JsonObject f = e.getAsJsonObject();
            if (file == null || (f.has("primary") && f.get("primary").getAsBoolean())) file = f;
        }
        if (file == null) { it.state = State.UNAVAILABLE; it.detail = "Sin archivo"; return; }
        String url = file.get("url").getAsString(), name = file.get("filename").getAsString();
        String sha = file.getAsJsonObject("hashes").get("sha512").getAsString();
        if (!url.startsWith(CDN) || !FILE.matcher(name).matches() || sha.length() != 128) {
            it.state = State.ERROR;
            it.detail = "Datos no válidos";
            return;
        }
        it.url = url; it.filename = name; it.sha512 = sha.toLowerCase(java.util.Locale.ROOT);
        it.size = file.has("size") ? file.get("size").getAsLong() : 0;
        it.state = State.MISSING;
        it.detail = "";
    }

    // ---------- Instalar ----------

    /** Descarga e instala los que faltan (en segundo plano). */
    public static void installMissing() {
        if (busy || missing() == 0) return;
        busy = true;
        message = "Instalando…";
        Thread t = new Thread(() -> {
            int ok = 0, fail = 0;
            try {
                Files.createDirectories(modsDir());
                for (Item it : ITEMS) {
                    if (it.state != State.MISSING) continue;
                    it.state = State.WORKING;
                    try {
                        install(it);
                        it.state = State.RESTART;
                        ok++;
                    } catch (Exception e) {
                        it.state = State.ERROR;
                        it.detail = e.getMessage() == null ? "Error" : e.getMessage();
                        fail++;
                    }
                }
                message = fail == 0 ? "Listo: " + ok + " instalados. Reinicia el juego para activarlos."
                        : ok + " instalados, " + fail + " con error.";
            } catch (Throwable e) {
                message = "Error: " + e.getMessage();
            } finally {
                busy = false;
            }
        }, "TSÁCHI Client optimizer install");
        t.setDaemon(true);
        t.start();
    }

    private static void install(Item it) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(it.url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Tsachi-Client");
        if (c.getResponseCode() != 200) throw new java.io.IOException("HTTP " + c.getResponseCode());
        byte[] bytes;
        try (InputStream in = c.getInputStream()) { bytes = readAll(in, MAX_BYTES); }
        MessageDigest md = MessageDigest.getInstance("SHA-512");
        StringBuilder hex = new StringBuilder();
        for (byte b : md.digest(bytes)) hex.append(String.format("%02x", b));
        if (!hex.toString().equals(it.sha512)) throw new java.io.IOException("La huella no coincide");
        Path dest = modsDir().resolve(it.filename), tmp = modsDir().resolve(it.filename + ".part");
        Files.write(tmp, bytes);
        Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Textos de estado para la pantalla. */
    public static String label(Item i) {
        switch (i.state) {
            case CHECKING: return "Comprobando…";
            case MISSING: return "Falta";
            case INSTALLED: return "Instalado";
            case RESTART: return "Reinicia";
            case UNAVAILABLE: return "No disponible";
            case WORKING: return "Instalando…";
            default: return "Error";
        }
    }

    static List<Item> copy() { return new ArrayList<>(ITEMS); }
}
