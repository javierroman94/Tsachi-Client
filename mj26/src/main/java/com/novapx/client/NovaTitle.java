package com.novapx.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Cambia la pantalla de inicio de Minecraft por la de Nova Client (solo la de Minecraft «pura»: no toca la de otros mods). */
public final class NovaTitle {
    /** Pantalla de Minecraft que el jugador pidió ver con el botón «Menú de Minecraft». */
    static Screen allowedVanilla;

    /** Si la pantalla de Nova falla por cualquier motivo, se vuelve a la de Minecraft y no se intenta más en esta sesión. */
    static boolean failed;

    private NovaTitle() {}

    static void showVanilla(Minecraft c) {
        TitleScreen vanilla = new TitleScreen();
        allowedVanilla = vanilla;
        Compat.open(c, vanilla);
    }

    static void fallback(Minecraft c, Throwable t) {
        failed = true;
        NovaClient.LOG.warn("La pantalla de inicio de TSÁCHI falló y se usa la de Minecraft: " + t);
        showVanilla(c);
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            Screen s = Compat.screen(c);
            if (s == null) { allowedVanilla = null; return; }
            if (!failed && s.getClass() == TitleScreen.class && s != allowedVanilla && NovaClient.modules != null) {
                try {
                    Compat.open(c, new NovaCanvasScreen(new TitleCanvas(NovaClient.modules)));
                } catch (Throwable t) {
                    fallback(c, t);
                }
            }
        });
    }
}
