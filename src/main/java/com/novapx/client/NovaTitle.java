package com.novapx.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

/** Cambia la pantalla de inicio de Minecraft por la de Nova Client (solo la de Minecraft «pura»: no toca la de otros mods). */
public final class NovaTitle {
    /** Pantalla de Minecraft que el jugador pidió ver con el botón «Menú de Minecraft». */
    static Screen allowedVanilla;

    /** Si la pantalla de Nova falla por cualquier motivo, se vuelve a la de Minecraft y no se intenta más en esta sesión. */
    static boolean failed;

    private NovaTitle() {}

    static void showVanilla(MinecraftClient c) {
        TitleScreen vanilla = new TitleScreen();
        allowedVanilla = vanilla;
        Env.open(c, vanilla);
    }

    static void fallback(MinecraftClient c, Throwable t) {
        failed = true;
        Env.warn("La pantalla de inicio de TSÁCHI falló y se usa la de Minecraft: " + t);
        showVanilla(c);
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            Screen s = c.currentScreen;
            if (s == null) { allowedVanilla = null; return; }
            if (!failed && s.getClass() == TitleScreen.class && s != allowedVanilla && NovaClient.modules != null) {
                try {
                    Env.open(c, new NovaCanvasScreen(new TitleCanvas(NovaClient.modules)));
                } catch (Throwable t) {
                    fallback(c, t);
                }
            }
        });
    }
}
