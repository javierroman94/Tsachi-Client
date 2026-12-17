package com.novapx.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

/** Pantalla que muestra un Canvas de Nova (editor del HUD, ajustes de un mod). El ratón lo lee Mouse en cada fotograma. */
public class NovaCanvasScreen extends Screen {
    public final Canvas canvas;
    private final Mouse mouse = new Mouse();

    public NovaCanvasScreen(Canvas canvas) {
        super(new LiteralText("TSÁCHI Client"));
        this.canvas = canvas;
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Gfx g = new Gfx(matrices);
        if (MinecraftClient.getInstance().world == null) NovaUi.backdrop(g, width, height);
        mouse.update();
        canvas.render(g, width, height, mouseX, mouseY, mouse);
        super.render(matrices, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) { mouse.press(button); return true; }

    @Override
    public void onClose() { canvas.back(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
