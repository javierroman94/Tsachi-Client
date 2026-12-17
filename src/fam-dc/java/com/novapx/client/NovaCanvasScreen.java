package com.novapx.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Pantalla que muestra un Canvas de Nova (editor del HUD, ajustes de un mod). El ratón lo lee Mouse en cada fotograma. */
public class NovaCanvasScreen extends NovaScreenBase {
    public final Canvas canvas;
    private final Mouse mouse = new Mouse();
    private boolean backgroundDone;

    public NovaCanvasScreen(Canvas canvas) {
        super(Text.literal("TSÁCHI Client"));
        this.canvas = canvas;
    }

    // Fondo: nada en el editor del HUD (se ve la partida); si no, el de Minecraft desenfocado o el de Nova.
    // Se pinta una sola vez por fotograma: desde 1.21.6 Minecraft no deja desenfocar dos veces.
    public void renderBackground(DrawContext ctx) { paintBackground(ctx, 0, 0, 0); }
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { paintBackground(ctx, mouseX, mouseY, delta); }

    private void paintBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (backgroundDone) return;
        backgroundDone = true;
        boolean inGame = this.client != null && this.client.world != null;
        if (canvas.showWorld() && inGame) return;
        if (!vanillaBlurBackground(ctx, mouseX, mouseY, delta) && !inGame) NovaUi.backdrop(new Gfx(ctx), width, height);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        try {
            paintBackground(ctx, mouseX, mouseY, delta);
            super.render(ctx, mouseX, mouseY, delta);
            mouse.update();
            canvas.render(new Gfx(ctx), width, height, mouseX, mouseY, mouse);
        } finally {
            backgroundDone = false;
        }
    }

    @Override
    protected boolean onMouseClick(double x, double y, int button) { mouse.press(button); return true; }

    @Override
    public void close() { canvas.back(); }

    @Override
    public boolean shouldPause() { return false; }
}
