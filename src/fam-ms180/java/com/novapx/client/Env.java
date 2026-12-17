package com.novapx.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Cosas pequeñas que cambian entre versiones (familia «ms180»). */
public final class Env {
    private static final Logger LOG = LogManager.getLogger("TSÁCHI Client");
    private Env() {}
    public static void info(String m) { LOG.info(m); }
    public static void warn(String m) { LOG.warn(m); }
    public static int getFov(MinecraftClient c) { return (int) c.options.fov; }
    public static void setFov(MinecraftClient c, int v) { c.options.fov = v; }
    public static int fps(MinecraftClient c) {
        try { return Integer.parseInt(c.fpsDebugString.split(" ")[0]); } catch (Exception e) { return 0; }
    }
    public static net.minecraft.client.option.KeyBinding[] moveKeys(MinecraftClient c) { return new net.minecraft.client.option.KeyBinding[]{ c.options.keyForward, c.options.keyLeft, c.options.keyBack, c.options.keyRight, c.options.keyJump }; }
    public static void open(MinecraftClient c, Screen s) { c.setScreen(s); }
    public static void initTitle() { NovaTitle.init(); }

    // Pantallas de Minecraft que abre la pantalla de inicio de Nova (sus nombres cambian entre versiones).
    public static Screen worldsScreen(Screen parent) { return new net.minecraft.client.gui.screen.world.SelectWorldScreen(parent); }
    public static Screen multiplayerScreen(Screen parent, MinecraftClient c) {
        return c.options.skipMultiplayerWarning ? new net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen(parent)
                : new net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen(parent);
    }
    public static Screen optionsScreen(Screen parent, MinecraftClient c) { return new net.minecraft.client.gui.screen.option.OptionsScreen(parent, c.options); }
    public static Screen skinScreen(Screen parent, MinecraftClient c) { return new net.minecraft.client.gui.screen.option.SkinOptionsScreen(parent, c.options); }
    public static String userName(MinecraftClient c) { return c.getSession().getUsername(); }
    public static java.util.List<String> resourcePacks(MinecraftClient c) { return c.options.resourcePacks; }
    public static boolean onGround(MinecraftClient c) { return c.player != null && c.player.isOnGround(); }

    /** {nombre, dirección} del servidor al que estás conectado; null si juegas solo. */
    public static String[] server(MinecraftClient c) {
        net.minecraft.client.network.ServerInfo i = c.getCurrentServerEntry();
        if (i == null) return null;
        return new String[]{i.name == null ? "" : i.name, i.address == null ? "" : i.address};
    }

    /** Nombre del bioma en el que está el jugador, en el idioma del juego (null si no se sabe). */
    public static String biome(MinecraftClient c) {
        if (c.world == null || c.player == null) return null;
        net.minecraft.util.Identifier id = c.world.getRegistryManager().get(net.minecraft.util.registry.Registry.BIOME_KEY).getId(c.world.getBiome(c.player.getBlockPos()));
        return id == null ? null : net.minecraft.client.resource.language.I18n.translate(net.minecraft.util.Util.createTranslationKey("biome", id));
    }
}
