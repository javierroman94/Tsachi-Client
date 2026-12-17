package com.novapx.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Nova Client para Minecraft 1.7.10 (Legacy Fabric). */
public class NovaClient implements ClientModInitializer {
    public static final String ID = "nova_client";
    public static final Logger LOG = LogManager.getLogger("TSÁCHI Client");
    public static ModuleManager modules;
    private static boolean menuWasDown;

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();
        Config.load(modules);
        LOG.info("[TSACHI] TSÁCHI Client cargado en 1.7.10 con {} módulos.", modules.all().size());
    }

    /** Lo llama el mixin de MinecraftClient en cada tick. */
    public static void tick(MinecraftClient client) {
        if (modules == null) return;
        boolean down = org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT);
        if (down && !menuWasDown && client.currentScreen == null && client.world != null) client.setScreen(new NovaMenuScreen(modules));
        menuWasDown = down;
        NovaTitle.tick(client);
        modules.tick(client);
    }
}
