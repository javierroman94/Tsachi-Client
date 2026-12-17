package com.novapx.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Scanner;

/**
 * Evento anunciado por un manifest.json: nombre, estado y hora de inicio. Se pide en segundo plano; si no hay conexión
 * o no hay dirección configurada, no se muestra nada.
 */
public final class EventFeed {
    // TSÁCHI aún no tiene servicio de eventos propio: sin dirección configurada no se consulta nada.
    private static final String MANIFEST = System.getProperty("tsachi.eventFeed", "");
    private static final long REFRESH_MS = 5 * 60 * 1000L;

    /** Evento leído (inmutable). status: "soon", "active" o "ended" (la misma regla que el launcher). */
    public static final class Event {
        public final String name, tagline, status;
        public final long startsAt; // ms, o 0 si no se sabe
        Event(String name, String tagline, String status, long startsAt) {
            this.name = name; this.tagline = tagline; this.status = status; this.startsAt = startsAt;
        }
    }

    private static volatile Event current;
    private static volatile boolean autoStart;
    private static volatile long fetchedAt;
    private static volatile boolean running;

    private EventFeed() {}

    /** El evento conocido (puede ser null). Pide uno nuevo en segundo plano si hace falta. */
    public static Event get() {
        if (MANIFEST.isEmpty()) return null;
        long now = System.currentTimeMillis();
        if (!running && now - fetchedAt > REFRESH_MS) {
            running = true;
            Thread t = new Thread(EventFeed::fetch, "TSÁCHI Client event feed");
            t.setDaemon(true);
            t.start();
        }
        Event e = current;
        if (e == null) return null;
        // Un evento programado con inicio automático pasa a «en curso» cuando llega la hora (igual que en el launcher).
        if ("soon".equals(e.status) && autoStart && e.startsAt > 0 && e.startsAt <= now)
            return new Event(e.name, e.tagline, "active", e.startsAt);
        return e;
    }

    private static void fetch() {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(MANIFEST).openConnection();
            c.setConnectTimeout(4000);
            c.setReadTimeout(4000);
            c.setRequestProperty("User-Agent", "Tsachi-Client");
            if (c.getResponseCode() != 200) return;
            String body;
            try (InputStream in = c.getInputStream(); Scanner sc = new Scanner(in, StandardCharsets.UTF_8.name())) {
                body = sc.useDelimiter("\\A").hasNext() ? sc.next() : "";
            }
            JsonObject root = new JsonParser().parse(body).getAsJsonObject();
            if (!root.has("event") || !root.get("event").isJsonObject()) { current = null; return; }
            JsonObject ev = root.getAsJsonObject("event");
            String name = clean(str(ev, "name"), 48);
            if (name.isEmpty()) { current = null; return; }
            String status = str(ev, "status");
            if (status.isEmpty()) status = ev.has("active") && !ev.get("active").getAsBoolean() ? "soon" : "active";
            if (!status.equals("soon") && !status.equals("active") && !status.equals("ended")) status = "ended";
            long starts = 0;
            try { starts = Instant.parse(str(ev, "startsAt")).toEpochMilli(); } catch (Exception ignored) {}
            autoStart = ev.has("autoStart") && ev.get("autoStart").isJsonPrimitive() && ev.get("autoStart").getAsBoolean();
            current = new Event(name, clean(str(ev, "tagline"), 140), status, starts);
        } catch (Throwable ignored) {
            // Sin conexión o datos raros: no se muestra nada.
        } finally {
            fetchedAt = System.currentTimeMillis();
            running = false;
        }
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    /** Texto venido de fuera: sin códigos de formato de Minecraft (§), sin saltos de línea y con largo máximo. */
    static String clean(String s, int max) {
        String t = s.replace('§', ' ').replaceAll("[\\r\\n\\t]+", " ").replaceAll("\\s+", " ").trim();
        return t.length() > max ? t.substring(0, max - 1) + "…" : t;
    }

    /** «en 2 d 4 h», «en 3 h 10 min», «en 5 min» hasta la hora dada. */
    public static String countdown(long at) {
        long ms = at - System.currentTimeMillis();
        if (ms <= 0) return "ya";
        long min = ms / 60000, h = min / 60, d = h / 24;
        if (d > 0) return "en " + d + " d " + (h % 24) + " h";
        if (h > 0) return "en " + h + " h " + (min % 60) + " min";
        return "en " + Math.max(1, min) + " min";
    }
}
