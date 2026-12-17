package com.novapx.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Comprueba una vez por sesión, en segundo plano, si hay una versión de Nova Client más nueva en las releases
 * de GitHub. Si no hay conexión o algo falla, simplemente no avisa.
 */
public final class UpdateCheck {
    private static final String LATEST = "https://api.github.com/repos/javierroman94/Tsachi-Client/releases/latest";
    public static final String RELEASES = "github.com/javierroman94/Tsachi-Client/releases";

    private static volatile boolean started;
    private static volatile String latest; // etiqueta de la última release (por ejemplo «v0.7.0»), o null

    private UpdateCheck() {}

    /** Empieza la comprobación (solo la primera vez). */
    public static void start() {
        if (started) return;
        started = true;
        Thread t = new Thread(UpdateCheck::run, "TSÁCHI Client update check");
        t.setDaemon(true);
        t.start();
    }

    private static void run() {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(LATEST).openConnection();
            c.setConnectTimeout(4000);
            c.setReadTimeout(4000);
            c.setRequestProperty("Accept", "application/vnd.github+json");
            c.setRequestProperty("User-Agent", "Tsachi-Client");
            if (c.getResponseCode() != 200) return;
            try (InputStream in = c.getInputStream(); Scanner sc = new Scanner(in, StandardCharsets.UTF_8.name())) {
                String body = sc.useDelimiter("\\A").hasNext() ? sc.next() : "";
                JsonObject o = new JsonParser().parse(body).getAsJsonObject();
                if (o.has("tag_name")) latest = o.get("tag_name").getAsString();
            }
        } catch (Throwable ignored) {
            // Sin conexión o sin permiso: no se avisa de nada.
        }
    }

    /** La versión nueva disponible (sin la «v»), o null si no hay ninguna más nueva que «current». */
    public static String newerThan(String current) {
        String l = latest;
        if (l == null) return null;
        String a = l.startsWith("v") ? l.substring(1) : l;
        return compare(a, current) > 0 ? a : null;
    }

    /** Compara versiones tipo 0.6.1 (ignora lo que va tras «+» o «-»). */
    static int compare(String a, String b) {
        String[] x = a.split("[+-]")[0].split("\\."), y = b.split("[+-]")[0].split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    private static int num(String s) {
        try { return Integer.parseInt(s.replaceAll("\\D", "")); } catch (NumberFormatException e) { return 0; }
    }
}
