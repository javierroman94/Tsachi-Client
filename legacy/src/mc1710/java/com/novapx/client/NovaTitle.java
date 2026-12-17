package com.novapx.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

/** Cambia la pantalla de inicio de Minecraft por la de Nova Client (solo la de Minecraft «pura»). */
public final class NovaTitle {
    /** Pantalla de Minecraft que el jugador pidió ver con el botón «Menú de Minecraft». */
    static Screen allowedVanilla;
    static boolean failed;

    private NovaTitle() {}

    static void showVanilla(MinecraftClient c) {
        TitleScreen vanilla = new TitleScreen();
        allowedVanilla = vanilla;
        c.setScreen(vanilla);
    }

    static void fallback(MinecraftClient c, Throwable t) {
        failed = true;
        NovaClient.LOG.warn("La pantalla de inicio de TSÁCHI falló y se usa la de Minecraft: " + t);
        showVanilla(c);
    }

    public static void tick(MinecraftClient c) {
        Screen s = c.currentScreen;
        if (s == null) { allowedVanilla = null; return; }
        if (!failed && s.getClass() == TitleScreen.class && s != allowedVanilla && NovaClient.modules != null) {
            try { c.setScreen(new NovaCanvasScreen(new TitleCanvas(NovaClient.modules))); }
            catch (Throwable t) { fallback(c, t); }
        }
    }
}
