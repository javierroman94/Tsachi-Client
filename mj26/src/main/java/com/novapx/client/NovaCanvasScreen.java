package com.novapx.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Pantalla que muestra un Canvas de Nova (inicio, ajustes de un mod, editor del HUD) en 26.x. */
public class NovaCanvasScreen extends Screen {
    public final Canvas canvas;
    private final Mouse mouse = new Mouse();

    public NovaCanvasScreen(Canvas canvas) {
        super(Component.literal("TSÁCHI Client"));
        this.canvas = canvas;
    }

    /** En el editor del HUD se ve la partida tal cual; si no, el fondo desenfocado de Minecraft. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (canvas.showWorld() && this.minecraft.level != null) return;
        super.extractBackground(g, mouseX, mouseY, delta);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        mouse.update();
        canvas.render(new Gfx(g), width, height, mouseX, mouseY, mouse);
    }

    /**
     * 0 = izquierdo y 1 = derecho, sea cual sea la numeración de esta versión de Minecraft: hasta 26.2 es 0 y 1 (GLFW),
     * pero 26.3 usa SDL y numera 1 y 3. Se comparan las constantes de Minecraft (el compilador pone las de cada versión).
     */
    private static int slot(int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) return 0;
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) return 1;
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int b = slot(event.button());
        if (b >= 0) { Nav.held[b] = true; mouse.press(b); }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int b = slot(event.button());
        if (b >= 0) Nav.held[b] = false;
        return true;
    }

    @Override
    public void removed() {
        Nav.held[0] = Nav.held[1] = false;
        super.removed();
    }

    @Override public void onClose() { canvas.back(); }
    @Override public boolean isPauseScreen() { return false; }
}
