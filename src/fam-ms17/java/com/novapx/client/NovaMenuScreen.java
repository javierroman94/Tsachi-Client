package com.novapx.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;

/** Menú de Nova Client (Shift derecho): panel de mods con pestañas, buscador y tarjetas ACTIVADO / DESACTIVADO. */
public class NovaMenuScreen extends Screen {
    private final ModuleManager modules;
    private final String version;
    private final long openedAt = System.currentTimeMillis();
    private final List<ButtonWidget> cards = new ArrayList<>();
    private final List<ButtonWidget> gears = new ArrayList<>();
    private MenuPainter.Layout layout;
    private TextFieldWidget search;
    /** Pantalla a la que se vuelve al cerrar (por ejemplo, la lista de Mod Menu); se mantiene al pasar por ajustes o el editor. */
    private static Screen returnTo;

    public NovaMenuScreen(ModuleManager modules) {
        super(new LiteralText("TSÁCHI Client"));
        this.modules = modules;
        this.version = FabricLoader.getInstance().getModContainer(NovaClient.ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("").split("\\+")[0];
    }

    /** Abre el panel desde otra pantalla (Mod Menu) y vuelve a ella al cerrarlo. */
    public NovaMenuScreen(ModuleManager modules, Screen parent) {
        this(modules);
        returnTo = parent;
    }

    private MenuPainter.Layout computeLayout() { return MenuPainter.layout(modules, width, height, new Gfx(null)::width); }

    /** Botón sin dibujo propio: el aspecto lo pone MenuPainter; el botón aporta clic, sonido y teclado. */
    private ButtonWidget invisible(NovaUi.Rect r, ButtonWidget.PressAction action) {
        ButtonWidget b = new ButtonWidget(r.x, r.y, r.w, r.h, new LiteralText(""), action);
        b.setAlpha(0f);
        addDrawableChild(b);
        return b;
    }

    @Override
    protected void init() {
        layout = computeLayout();
        // Los engranajes van antes que las tarjetas: así un clic en el engranaje no activa ni desactiva el mod.
        gears.clear();
        for (Module m : modules.all()) {
            gears.add(invisible(new NovaUi.Rect(0, 0, 12, 12),
                    x -> Nav.openCanvas(new SettingsCanvas(modules, m))));
        }
        cards.clear();
        for (Module m : modules.all()) {
            cards.add(invisible(new NovaUi.Rect(0, 0, layout.cardW, layout.cardH), x -> {
                m.toggle();
                Config.save(modules);
                relayout();
            }));
        }
        for (int i = 0; i < layout.tabs.size(); i++) {
            String id = layout.tabIds.get(i);
            invisible(layout.tabs.get(i), x -> { MenuPainter.category = id; relayout(); });
        }
        NovaUi.Rect s = layout.search;
        search = new TextFieldWidget(MinecraftClient.getInstance().textRenderer, s.x + 17, s.y + 4, s.w - 21, 10, new LiteralText("Buscar mods"));
        search.setDrawsBackground(false);
        search.setMaxLength(32);
        search.setText(MenuPainter.query);
        search.setChangedListener(q -> { MenuPainter.query = q; relayout(); });
        addDrawableChild(search);
        invisible(layout.hud, x -> Nav.openCanvas(new HudEditor(modules, () -> Nav.openMenu(modules))));
        invisible(layout.options, x -> Env.open(MinecraftClient.getInstance(), new OptionsScreen(this, MinecraftClient.getInstance().options)));
        invisible(layout.close, x -> onClose());
        relayout();
    }

    /** Recoloca las tarjetas según la pestaña y la búsqueda (sin rehacer la pantalla, así el buscador no pierde el foco). */
    private void relayout() {
        layout = computeLayout();
        for (int i = 0; i < cards.size(); i++) {
            NovaUi.Rect r = layout.cards[i];
            ButtonWidget b = cards.get(i);
            b.visible = r != null;
            if (r != null) { b.x = r.x; b.y = r.y; }
            NovaUi.Rect gr = layout.gears[i];
            ButtonWidget gb = gears.get(i);
            gb.visible = gr != null;
            if (gr != null) { gb.x = gr.x; gb.y = gr.y; }
        }
    }

    @Override
    public void tick() { search.tick(); }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        MenuPainter.draw(new Gfx(matrices), modules, layout, version, width, height, mouseX, mouseY, search.isFocused(), openedAt);
        super.render(matrices, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Screen back = returnTo;
        returnTo = null;
        if (back != null) Env.open(MinecraftClient.getInstance(), back);
        else super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
