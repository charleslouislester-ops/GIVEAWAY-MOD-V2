package com.twitchgiveaway;

import com.twitchgiveaway.core.Config;
import com.twitchgiveaway.core.G;
import com.twitchgiveaway.core.Session;
import com.twitchgiveaway.core.TwitchChat;
import com.twitchgiveaway.games.Games;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Compact, tabbed giveaway control panel. */
public class DashboardScreen extends Screen {
    private static final int PANEL_W = 448, PANEL_H = 344;
    private enum Tab { GIVEAWAY, CHATS, GAME, HUD, STYLE, BOARD, LOOK }
    private Tab tab = Tab.GIVEAWAY;

    private EditBox channelBox, prizeBox, minutesBox, titleBox;
    private EditBox[] appearanceBoxes = new EditBox[5];
    private Button applyAppearanceBtn;
    private Button connectBtn, disconnectBtn, startBtn, nowBtn, cancelBtn, testBtn;
    private int left, top;

    public DashboardScreen() { super(Component.literal(Config.giveawayTitle)); }

    @Override
    protected void init() {
        left = Math.max(4, (width - PANEL_W) / 2 + Config.dashboardX);
        top = Math.max(4, (height - PANEL_H) / 2 + Config.dashboardY);
        int x = left + 12, y = top + 82;

        // Tabs stay visible on every page.
        String[] labels = {"Giveaway", "Chats", "Game", "HUD", "Style", "Board", "Look"};
        int[] widths = {63, 52, 48, 42, 48, 50, 43};
        int tx = left + 8;
        for (int i = 0; i < labels.length; i++) {
            final Tab target = Tab.values()[i];
            int tw = widths[i];
            addRenderableWidget(Button.builder(Component.literal(labels[i]), b -> switchTab(target))
                .bounds(tx, top + 34, tw, 20).build());
            tx += tw + 4;
        }

        if (tab == Tab.GIVEAWAY || tab == Tab.CHATS) {
            channelBox = new EditBox(font, x, y, 188, 19, Component.literal("Twitch channel"));
            channelBox.setMaxLength(40); channelBox.setValue(Config.channel); addRenderableWidget(channelBox);
            connectBtn = Button.builder(Component.literal("Connect"), b -> { saveFields(); TwitchChat.connect(channelBox.getValue()); })
                .bounds(x + 194, y, 105, 20).build(); addRenderableWidget(connectBtn);
            disconnectBtn = Button.builder(Component.literal("Disconnect"), b -> TwitchChat.disconnect())
                .bounds(x + 305, y, 119, 20).build(); addRenderableWidget(disconnectBtn);
        }

        if (tab == Tab.GIVEAWAY) {
            titleBox = new EditBox(font, x, y + 130, 208, 19, Component.literal("Giveaway title"));
            titleBox.setMaxLength(48); titleBox.setValue(Config.giveawayTitle); addRenderableWidget(titleBox);
            prizeBox = new EditBox(font, x, y + 100, 208, 19, Component.literal("Prize"));
            prizeBox.setMaxLength(60); prizeBox.setValue(Config.prize); addRenderableWidget(prizeBox);
            minutesBox = new EditBox(font, x + 216, y + 55, 62, 19, Component.literal("Minutes"));
            minutesBox.setMaxLength(6); minutesBox.setValue(Config.minutes); addRenderableWidget(minutesBox);

            addRenderableWidget(Button.builder(Component.literal("‹"), b -> { Config.game = Math.floorMod(Config.game - 1, Games.ALL.size()); Config.save(); })
                .bounds(x, y + 55, 28, 20).build());
            addRenderableWidget(Button.builder(Component.literal("All games"), b -> switchTab(Tab.GAME))
                .bounds(x + 322, y + 60, 102, 20).build());
            addRenderableWidget(Button.builder(Component.literal("›"), b -> { Config.game = (Config.game + 1) % Games.ALL.size(); Config.save(); })
                .bounds(x + 180, y + 55, 28, 20).build());

            int by = top + 260;
            startBtn = Button.builder(Component.literal("Start giveaway"), b -> {
                saveFields();
                if (Session.I.start(Config.game, Config.prize, Config.minutesValue()) && !TwitchChat.isRunning())
                    Session.I.notice = "Not connected to Twitch - only test viewers can join";
            }).bounds(x, by, 132, 22).build(); addRenderableWidget(startBtn);
            nowBtn = Button.builder(Component.literal("Start game"), b -> Session.I.startGameNow())
                .bounds(x + 138, by, 92, 22).build(); addRenderableWidget(nowBtn);
            testBtn = Button.builder(Component.literal("Add 5 test"), b -> Session.I.addTestViewers(5))
                .bounds(x + 236, by, 82, 22).build(); addRenderableWidget(testBtn);
            cancelBtn = Button.builder(Component.literal("Cancel giveaway"), b -> Session.I.cancel())
                .bounds(x + 324, by, 100, 22).build(); addRenderableWidget(cancelBtn);
        } else if (tab == Tab.CHATS) {
            addRenderableWidget(Button.builder(Component.literal("Disconnect all"), b -> TwitchChat.disconnect())
                .bounds(x, y + 54, 130, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Back to giveaway"), b -> switchTab(Tab.GIVEAWAY))
                .bounds(x + 138, y + 54, 140, 22).build());
        } else if (tab == Tab.GAME) {
            int cols = 4, bw = 102, bh = 22;
            for (int i = 0; i < Games.ALL.size(); i++) {
                final int index = i;
                addRenderableWidget(Button.builder(Component.literal(Games.nameOf(i)), b -> { Config.game = index; Config.save(); })
                    .bounds(x + (i % cols) * 106, y + (i / cols) * 26, bw, bh).build());
            }
        } else if (tab == Tab.HUD) {
            addRenderableWidget(Button.builder(Component.literal("Move HUD"), b -> minecraft.gui.setScreen(new LayoutPositionScreen(LayoutPositionScreen.Target.HUD))).bounds(x, y, 130, 22).build());
            addRenderableWidget(Button.builder(Component.literal("HUD −"), b -> { Config.hudScale = Math.max(.35, Config.hudScale - .05); Config.save(); }).bounds(x, y + 30, 90, 22).build());
            addRenderableWidget(Button.builder(Component.literal("HUD +"), b -> { Config.hudScale = Math.min(2, Config.hudScale + .05); Config.save(); }).bounds(x + 98, y + 30, 90, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Reset HUD"), b -> { Config.hudX = -1; Config.hudY = 8; Config.save(); }).bounds(x, y + 60, 130, 22).build());
        } else if (tab == Tab.STYLE) {
            addRenderableWidget(Button.builder(Component.literal("Theme: " + new String[]{"Purple", "Ice blue", "Rose"}[Math.floorMod(Config.themePreset, 3)]), b -> { applyAppearance(); Config.applyDashboardPreset(Config.themePreset + 1); clearWidgets(); init(); }).bounds(x, y, 190, 22).build());
            String[] names = {"Background", "Panel", "Accent", "Text", "Muted"};
            int[] values = {Config.dashBackground, Config.dashPanel, Config.dashAccent, Config.dashText, Config.dashMuted};
            for (int i=0;i<5;i++) {
                int row=i/2, col=i%2, bx=x+col*210, by=y+34+row*48;
                appearanceBoxes[i] = new EditBox(font, bx, by+14, 116, 19, Component.literal(names[i] + " HEX"));
                appearanceBoxes[i].setMaxLength(8); appearanceBoxes[i].setValue(Config.hex(values[i])); addRenderableWidget(appearanceBoxes[i]);
            }
            addRenderableWidget(Button.builder(Component.literal("Apply colours"), b -> applyAppearance()).bounds(x+250, y+132, 150, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Panel −"), b -> { Config.dashboardScale = Math.max(.7, Config.dashboardScale - .05); Config.save(); }).bounds(x, y + 184, 100, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Panel +"), b -> { Config.dashboardScale = Math.min(1.3, Config.dashboardScale + .05); Config.save(); }).bounds(x + 108, y + 184, 100, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Reset panel size"), b -> { Config.dashboardScale = 1; Config.save(); }).bounds(x, y + 214, 150, 22).build());
        } else if (tab == Tab.BOARD) {
            addRenderableWidget(Button.builder(Component.literal("Move panel"), b -> minecraft.gui.setScreen(new LayoutPositionScreen(LayoutPositionScreen.Target.PANEL))).bounds(x, y, 130, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Reset panel position"), b -> { Config.dashboardX = 0; Config.dashboardY = 0; Config.save(); }).bounds(x, y + 30, 160, 22).build());
        } else if (tab == Tab.LOOK) {
            addRenderableWidget(Button.builder(Component.literal("Theme: " + new String[]{"Purple", "Ice blue", "Rose"}[Math.floorMod(Config.lookPreset, 3)]), b -> { applyAppearance(); Config.applyLookPreset(Config.lookPreset + 1); clearWidgets(); init(); }).bounds(x, y, 220, 22).build());
            String[] names = {"Background", "Panel", "Accent", "Text"};
            int[] values = {Config.lookBackground, Config.lookPanel, Config.lookAccent, Config.lookText};
            for (int i=0;i<4;i++) {
                int row=i/2, col=i%2, bx=x+col*210, by=y+36+row*48;
                appearanceBoxes[i] = new EditBox(font, bx, by+14, 116, 19, Component.literal(names[i] + " HEX"));
                appearanceBoxes[i].setMaxLength(8); appearanceBoxes[i].setValue(Config.hex(values[i])); addRenderableWidget(appearanceBoxes[i]);
            }
            addRenderableWidget(Button.builder(Component.literal("Apply colours"), b -> applyAppearance()).bounds(x+250, y+132, 150, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Move arena"), b -> minecraft.gui.setScreen(new LayoutPositionScreen(LayoutPositionScreen.Target.ARENA))).bounds(x, y + 184, 130, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Arena −"), b -> { Config.arenaScale = Math.max(.5, Config.arenaScale - .05); Config.save(); }).bounds(x, y + 214, 100, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Arena +"), b -> { Config.arenaScale = Math.min(1.5, Config.arenaScale + .05); Config.save(); }).bounds(x + 108, y + 214, 100, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Reset arena"), b -> { Config.arenaX = -1; Config.arenaY = -1; Config.arenaScale = 1; Config.save(); }).bounds(x, y + 244, 130, 22).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(left + PANEL_W - 66, top + 8, 54, 18).build());
    }

    private void applyAppearance() {
        if (tab == Tab.STYLE) {
            if (appearanceBoxes[0] != null) Config.dashBackground = Config.parseColor(appearanceBoxes[0].getValue(), Config.dashBackground);
            if (appearanceBoxes[1] != null) Config.dashPanel = Config.parseColor(appearanceBoxes[1].getValue(), Config.dashPanel);
            if (appearanceBoxes[2] != null) Config.dashAccent = Config.parseColor(appearanceBoxes[2].getValue(), Config.dashAccent);
            if (appearanceBoxes[3] != null) Config.dashText = Config.parseColor(appearanceBoxes[3].getValue(), Config.dashText);
            if (appearanceBoxes[4] != null) Config.dashMuted = Config.parseColor(appearanceBoxes[4].getValue(), Config.dashMuted);
        } else if (tab == Tab.LOOK) {
            if (appearanceBoxes[0] != null) Config.lookBackground = Config.parseColor(appearanceBoxes[0].getValue(), Config.lookBackground);
            if (appearanceBoxes[1] != null) Config.lookPanel = Config.parseColor(appearanceBoxes[1].getValue(), Config.lookPanel);
            if (appearanceBoxes[2] != null) Config.lookAccent = Config.parseColor(appearanceBoxes[2].getValue(), Config.lookAccent);
            if (appearanceBoxes[3] != null) Config.lookText = Config.parseColor(appearanceBoxes[3].getValue(), Config.lookText);
        }
        Config.save();
    }

    private void switchTab(Tab next) {
        saveFields();
        if (tab == Tab.STYLE || tab == Tab.LOOK) applyAppearance();
        tab = next;
        clearWidgets();
        init();
    }

    private double unscaleX(double x) { return left + (x - left) / Config.dashboardScale; }
    private double unscaleY(double y) { return top + (y - top) / Config.dashboardScale; }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(new MouseButtonEvent(unscaleX(event.x()), unscaleY(event.y()), event.buttonInfo()), doubleClick);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return super.mouseDragged(new MouseButtonEvent(unscaleX(event.x()), unscaleY(event.y()), event.buttonInfo()), dragX / Config.dashboardScale, dragY / Config.dashboardScale);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(new MouseButtonEvent(unscaleX(event.x()), unscaleY(event.y()), event.buttonInfo()));
    }

    private void saveFields() {
        if (channelBox != null) Config.channel = channelBox.getValue().trim();
        if (prizeBox != null) Config.prize = prizeBox.getValue().trim();
        if (minutesBox != null) Config.minutes = minutesBox.getValue().trim();
        if (titleBox != null) { String value = titleBox.getValue().trim(); if (!value.isEmpty()) Config.giveawayTitle = value; }
        Config.save();
    }

    @Override public void onClose() { saveFields(); if (tab == Tab.STYLE || tab == Tab.LOOK) applyAppearance(); super.onClose(); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        Session s = Session.I;
        boolean running = TwitchChat.isRunning();
        if (connectBtn != null) connectBtn.active = !running;
        if (disconnectBtn != null) disconnectBtn.active = running;
        if (startBtn != null) startBtn.active = s.phase == Session.Phase.IDLE;
        if (nowBtn != null) nowBtn.active = s.phase == Session.Phase.JOINING;
        if (cancelBtn != null) cancelBtn.active = s.phase != Session.Phase.IDLE;
        if (testBtn != null) testBtn.active = s.phase == Session.Phase.JOINING;

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(left, top);
        pose.scale((float) Config.dashboardScale, (float) Config.dashboardScale);
        pose.translate(-left, -top);

        graphics.fill(left - 2, top - 2, left + PANEL_W + 2, top + PANEL_H + 2, Config.dashPanel);
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, Config.dashBackground);
        graphics.fill(left, top, left + PANEL_W, top + 3, Config.dashAccent);
        graphics.fill(left, top, left + 2, top + PANEL_H, Config.dashAccent);
        graphics.outline(left, top, PANEL_W, PANEL_H, Config.dashAccent);
        graphics.text(font, G.cut(new McCanvas(graphics, font), Config.giveawayTitle.toUpperCase(), PANEL_W - 90), left + 12, top + 10, Config.dashAccent, true);
        graphics.text(font, "Close", left + PANEL_W - 58, top + 13, Config.dashText, false);
        graphics.fill(left + 8, top + 58, left + PANEL_W - 8, top + 59, 0xFF49335F);

        super.extractRenderState(graphics, (int) unscaleX(mouseX), (int) unscaleY(mouseY), delta);

        int x = left + 12, y = top + 82;
        int muted = Config.dashMuted, accent = Config.dashAccent, bright = Config.dashText;
        if (tab == Tab.GIVEAWAY) {
            graphics.text(font, "LIVE CHATS", x, y - 22, accent, true);
            graphics.text(font, TwitchChat.status(), x, y + 24, running ? 0xFF75E6B3 : muted, false);
            graphics.text(font, "GAME MODE", x, y + 47, muted, false);
            graphics.text(font, G.cut(new McCanvas(graphics, font), Games.nameOf(Config.game), 138), x + 34, y + 60, bright, true);
            graphics.text(font, "ENTRY TIME", x + 220, y + 47, muted, false);
            graphics.text(font, Config.minutes + " min", x + 220, y + 60, accent, true);
            graphics.text(font, "PRIZE", x, y + 83, muted, false);
            graphics.text(font, "GIVEAWAY TITLE", x, y + 119, muted, false);
            graphics.text(font, "JOIN COMMAND", x + 220, y + 83, muted, false);
            graphics.text(font, "!join YourIGN", x + 220, y + 103, accent, true);
            graphics.text(font, s.joined() + " joined  •  " + (s.phase == Session.Phase.JOINING ? G.clock(s.msLeft()) + " left" : "Ready"), x, y + 128, 0xFF75E6B3, true);
            String state = switch (s.phase) { case IDLE -> "Ready to start"; case JOINING -> "Entries are open"; case PLAYING -> "Game running"; case WINNER -> "Winner: " + s.winnerName; };
            graphics.text(font, G.cut(new McCanvas(graphics, font), state, PANEL_W - 24), x, y + 145, bright, false);
            graphics.text(font, "Tip: viewers enter with !join TheirMinecraftIGN", x, top + 248, muted, false);
        } else if (tab == Tab.CHATS) {
            graphics.text(font, "TWITCH CHAT CONNECTION", x, y - 22, accent, true);
            graphics.text(font, "Connect to the channel whose chat will control entries.", x, y + 32, muted, false);
            graphics.text(font, "Connection: " + TwitchChat.status(), x, y + 78, running ? 0xFF75E6B3 : muted, true);
            graphics.text(font, "Only chat messages are read; the mod does not send messages.", x, y + 104, muted, false);
        } else if (tab == Tab.GAME) {
            graphics.text(font, "CHOOSE A GIVEAWAY GAME", x, y - 22, accent, true);
            graphics.text(font, "Selected: " + Games.nameOf(Config.game), x, y + 145, bright, true);
            graphics.text(font, "Choose a game above, then return to Giveaway.", x, y + 168, muted, false);
        } else if (tab == Tab.HUD) {
            graphics.text(font, "HUD POSITION & SIZE", x, y - 22, accent, true);
            graphics.text(font, "Scale: " + Math.round(Config.hudScale * 100) + "%", x, y + 96, bright, true);
        } else if (tab == Tab.STYLE) {
            graphics.text(font, "DASHBOARD STYLE  •  Enter HEX colours, then Apply", x, y - 22, accent, true);
            graphics.text(font, "Background", x, y + 38, muted, false); graphics.text(font, "Panel", x + 210, y + 38, muted, false);
            graphics.text(font, "Accent", x, y + 86, muted, false); graphics.text(font, "Text", x + 210, y + 86, muted, false);
            graphics.text(font, "Muted text", x, y + 134, muted, false);
            graphics.text(font, "Panel scale: " + Math.round(Config.dashboardScale * 100) + "%", x, y + 64, bright, true);
        } else if (tab == Tab.BOARD) {
            graphics.text(font, "PANEL POSITION", x, y - 22, accent, true);
            graphics.text(font, "Drag the panel using the move panel screen.", x, y + 64, muted, false);
        } else if (tab == Tab.LOOK) {
            graphics.text(font, "HUD & ARENA LOOK  •  Enter HEX colours, then Apply", x, y - 22, accent, true);
            graphics.text(font, "Background", x, y + 40, muted, false); graphics.text(font, "Panel", x + 210, y + 40, muted, false);
            graphics.text(font, "Accent", x, y + 88, muted, false); graphics.text(font, "Text", x + 210, y + 88, muted, false);
            graphics.text(font, "Arena scale: " + Math.round(Config.arenaScale * 100) + "%", x, y + 96, bright, true);
        }
        pose.popMatrix();
    }
}
