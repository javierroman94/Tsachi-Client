package com.novapx.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Menú de Nova Client (Shift derecho): panel de mods con pestañas, buscador y tarjetas ACTIVADO / DESACTIVADO. */
public class NovaMenuScreen extends NovaScreenBase {
    private final ModuleManager modules;
    private final String version;
    private final long openedAt = System.currentTimeMillis();
    private final List<ButtonWidget> cards = new ArrayList<>();
    private final List<ButtonWidget> gears = new ArrayList<>();
    private MenuPainter.Layout layout;
    private TextFieldWidget search;
    /** Pantalla a la que se vuelve al cerrar (por ejemplo, la lista de Mod Menu); se mantiene al pasar por ajustes o el editor. */
    private static Screen returnTo;
    private boolean backgroundDone;

    public NovaMenuScreen(ModuleManager modules) {
        super(Text.literal("TSÁCHI Client"));
        this.modules = modules;
        this.version = FabricLoader.getInstance().getModContainer(NovaClient.ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("").split("\\+")[0];
    }

    /** Abre el panel desde otra pantalla (Mod Menu) y vuelve a ella al cerrarlo. */
    public NovaMenuScreen(ModuleManager modules, Screen parent) {
        this(modules);
        returnTo = parent;
    }

    /** Botón sin dibujo propio: el aspecto lo pone MenuPainter; el botón aporta clic, sonido y teclado. */
    private ButtonWidget invisible(NovaUi.Rect r, Text narration, ButtonWidget.PressAction action) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), action).dimensions(r.x, r.y, r.w, r.h)
                .narrationSupplier(s -> narration.copy()).build();
        b.setAlpha(0f);
        return addDrawableChild(b);
    }

    @Override
    protected void init() {
        layout = MenuPainter.layout(modules, width, height, this.textRenderer::getWidth);
        // El panel se dibuja como un elemento más, así queda encima del fondo desenfocado de Minecraft.
        addDrawable((ctx, mouseX, mouseY, delta) -> MenuPainter.draw(new Gfx(ctx), modules, layout, version, width, height,
                mouseX, mouseY, search != null && search.isFocused(), openedAt));

        // Los engranajes van antes que las tarjetas: así un clic en el engranaje no activa ni desactiva el mod.
        gears.clear();
        for (Module m : modules.all()) {
            gears.add(invisible(new NovaUi.Rect(0, 0, 12, 12), Text.literal("Ajustes de " + m.name),
                    x -> Nav.openCanvas(new SettingsCanvas(modules, m))));
        }
        cards.clear();
        for (Module m : modules.all()) {
            ButtonWidget b = invisible(new NovaUi.Rect(0, 0, layout.cardW, layout.cardH), Text.literal(m.name), x -> {
                m.toggle();
                Config.save(modules);
                relayout();
            });
            cards.add(b);
        }
        for (int i = 0; i < layout.tabs.size(); i++) {
            String id = layout.tabIds.get(i);
            invisible(layout.tabs.get(i), Text.literal(layout.tabNames.get(i)), x -> { MenuPainter.category = id; relayout(); });
        }
        NovaUi.Rect s = layout.search;
        search = new TextFieldWidget(this.textRenderer, s.x + 17, s.y + 4, s.w - 21, 10, Text.literal("Buscar mods"));
        search.setDrawsBackground(false);
        search.setMaxLength(32);
        search.setText(MenuPainter.query);
        search.setChangedListener(q -> { MenuPainter.query = q; relayout(); });
        addDrawableChild(search);
        invisible(layout.hud, Text.literal("Editar HUD"),
                x -> Nav.openCanvas(new HudEditor(modules, () -> Nav.openMenu(modules))));
        invisible(layout.options, Text.literal("Opciones"), x -> this.client.setScreen(new OptionsScreen(this, this.client.options)));
        invisible(layout.close, Text.literal("Cerrar"), x -> close());
        relayout();
    }

    /** Recoloca las tarjetas según la pestaña y la búsqueda (sin rehacer la pantalla, así el buscador no pierde el foco). */
    private void relayout() {
        layout = MenuPainter.layout(modules, width, height, this.textRenderer::getWidth);
        for (int i = 0; i < cards.size(); i++) {
            NovaUi.Rect r = layout.cards[i];
            ButtonWidget b = cards.get(i);
            b.visible = r != null;
            if (r != null) b.setPosition(r.x, r.y);
            NovaUi.Rect gr = layout.gears[i];
            ButtonWidget gb = gears.get(i);
            gb.visible = gr != null;
            if (gr != null) gb.setPosition(gr.x, gr.y);
        }
    }

    // Fondo: el de Minecraft (mundo o panorama desenfocado) si esta versión lo tiene; si no, fuera de partida, el propio de Nova.
    // Se pinta una sola vez por fotograma: desde 1.21.6 Minecraft no deja desenfocar dos veces.
    public void renderBackground(DrawContext ctx) { paintBackground(ctx, 0, 0, 0); }
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { paintBackground(ctx, mouseX, mouseY, delta); }

    private void paintBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (backgroundDone) return;
        backgroundDone = true;
        if (!vanillaBlurBackground(ctx, mouseX, mouseY, delta) && this.client != null && this.client.world == null)
            NovaUi.backdrop(new Gfx(ctx), width, height);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        try {
            paintBackground(ctx, mouseX, mouseY, delta);
            super.render(ctx, mouseX, mouseY, delta);
        } finally {
            backgroundDone = false;
        }
    }

    @Override
    public void close() {
        Screen back = returnTo;
        returnTo = null;
        if (back != null) this.client.setScreen(back);
        else super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
