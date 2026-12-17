package com.novapx.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Menú de Nova Client (Shift derecho): panel de mods con pestañas, buscador y tarjetas ACTIVADO / DESACTIVADO. */
public class NovaMenuScreen extends Screen {
    private final ModuleManager modules;
    private final String version;
    private final long openedAt = System.currentTimeMillis();
    private final List<Button> cards = new ArrayList<>();
    private final List<Button> gears = new ArrayList<>();
    private MenuPainter.Layout layout;
    private EditBox search;
    /** Pantalla a la que se vuelve al cerrar (por ejemplo, la lista de Mod Menu); se mantiene al pasar por ajustes o el editor. */
    private static Screen returnTo;

    public NovaMenuScreen(ModuleManager modules) {
        super(Component.literal("TSÁCHI Client"));
        this.modules = modules;
        this.version = FabricLoader.getInstance().getModContainer(NovaClient.ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("").split("\\+")[0];
    }

    /** Abre el panel desde otra pantalla (Mod Menu) y vuelve a ella al cerrarlo. */
    public NovaMenuScreen(ModuleManager modules, Screen parent) {
        this(modules);
        returnTo = parent;
    }

    private MenuPainter.Layout computeLayout() { return MenuPainter.layout(modules, width, height, font::width); }

    /** Botón sin dibujo propio: el aspecto lo pone MenuPainter; el botón aporta clic, sonido y teclado. */
    private Button invisible(NovaUi.Rect r, String narration, Button.OnPress action) {
        Button b = Button.builder(Component.empty(), action).bounds(r.x, r.y, r.w, r.h)
                .createNarration(s -> Component.literal(narration)).build();
        b.setAlpha(0f);
        return addRenderableWidget(b);
    }

    @Override
    protected void init() {
        layout = computeLayout();
        // Los engranajes van antes que las tarjetas: así un clic en el engranaje no activa ni desactiva el mod.
        gears.clear();
        for (Module m : modules.all()) {
            gears.add(invisible(new NovaUi.Rect(0, 0, 12, 12), "Ajustes de " + m.name, x -> Nav.openCanvas(new SettingsCanvas(modules, m))));
        }
        cards.clear();
        for (Module m : modules.all()) {
            cards.add(invisible(new NovaUi.Rect(0, 0, layout.cardW, layout.cardH), m.name, x -> {
                m.toggle();
                Config.save(modules);
                relayout();
            }));
        }
        for (int i = 0; i < layout.tabs.size(); i++) {
            String id = layout.tabIds.get(i);
            invisible(layout.tabs.get(i), layout.tabNames.get(i), x -> { MenuPainter.category = id; relayout(); });
        }
        NovaUi.Rect s = layout.search;
        search = new EditBox(font, s.x + 17, s.y + 4, s.w - 21, 10, Component.literal("Buscar mods"));
        search.setBordered(false);
        search.setMaxLength(32);
        search.setValue(MenuPainter.query);
        search.setResponder(q -> { MenuPainter.query = q; relayout(); });
        addRenderableWidget(search);
        invisible(layout.hud, "Editar HUD", x -> Nav.openCanvas(new HudEditor(modules, () -> Nav.openMenu(modules))));
        invisible(layout.options, "Opciones", x -> Compat.open(minecraft, Compat.optionsScreen(this, minecraft)));
        invisible(layout.close, "Cerrar", x -> onClose());
        relayout();
    }

    /** Recoloca las tarjetas según la pestaña y la búsqueda (sin rehacer la pantalla, así el buscador no pierde el foco). */
    private void relayout() {
        layout = computeLayout();
        for (int i = 0; i < cards.size(); i++) {
            NovaUi.Rect r = layout.cards[i];
            Button b = cards.get(i);
            b.visible = r != null;
            if (r != null) { b.setX(r.x); b.setY(r.y); }
            NovaUi.Rect gr = layout.gears[i];
            Button gb = gears.get(i);
            gb.visible = gr != null;
            if (gr != null) { gb.setX(gr.x); gb.setY(gr.y); }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        MenuPainter.draw(new Gfx(g), modules, layout, version, width, height, mouseX, mouseY, search != null && search.isFocused(), openedAt);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Screen back = returnTo;
        returnTo = null;
        if (back != null) Compat.open(minecraft, back);
        else super.onClose();
    }

    @Override public boolean isPauseScreen() { return false; }
}
