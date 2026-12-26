package com.ipodmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class IpodScreen extends Screen {
    private EditBox input;
    private int x, y, ticks;
    private boolean logged;

    public IpodScreen() { super(Component.literal("iPod")); }

    @Override
    protected void init() {
        x = width / 2 - 70;
        y = height / 2 - 115;
        logged = Spotify.loggedIn();
        input = new EditBox(font, x + 14, y + 80, 112, 18, Component.literal("Texto"));
        input.setMaxLength(100);
        input.setHint(Component.literal(logged ? "Buscar canción" : "Client ID"));
        if (!logged) input.setValue(Spotify.clientId());
        addRenderableWidget(input);

        if (!logged) {
            button("Conectar Spotify", 20, 130, 100, () -> Spotify.login(input.getValue()));
            return;
        }
        button("▶ Buscar y tocar", 20, 102, 100, () -> Spotify.search(input.getValue()));
        // Rueda del iPod
        button("Vol +", 50, 130, 40, () -> Spotify.changeVolume(10));
        button("|<<", 14, 154, 34, Spotify::previous);
        button("▶/||", 52, 154, 36, Spotify::toggle);
        button(">>|", 92, 154, 34, Spotify::next);
        button("Vol -", 50, 178, 40, () -> Spotify.changeVolume(-10));
        Spotify.refresh();
    }

    private void button(String text, int dx, int dy, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x + dx, y + dy, w, 20).build());
    }

    @Override
    public void tick() {
        if (logged != Spotify.loggedIn()) rebuildWidgets();
        else if (++ticks % 60 == 0) Spotify.refresh();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        g.fill(x, y, x + 140, y + 230, 0xFFC8CCD4);
        g.fill(x + 10, y + 10, x + 130, y + 75, 0xFF101418);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        line(g, Spotify.track, 22, 0xFFFFFFFF);
        line(g, Spotify.artist, 36, 0xFFAAAAAA);
        line(g, logged ? "Volumen " + Spotify.volume + "%" : "Sin conectar", 56, 0xFF1ED760);
        g.centeredText(font, font.plainSubstrByWidth(Spotify.status, 220), x + 70, y + 215, 0xFF202020);
    }

    private void line(GuiGraphicsExtractor g, String s, int dy, int color) {
        g.centeredText(font, font.plainSubstrByWidth(s, 112), x + 70, y + dy, color);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
