package com.twitchgiveaway;

import com.twitchgiveaway.core.Config;
import com.twitchgiveaway.core.Session;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Shared dimmed positioning editor for the dashboard panel, game arena and giveaway HUD. */
public final class LayoutPositionScreen extends Screen {
    public enum Target { PANEL, HUD, ARENA }
    private final Target target;
    private boolean dragging;
    private double grabX, grabY;

    public LayoutPositionScreen(Target target) {
        super(Component.literal("Position " + target.name()));
        this.target = target;
    }

    @Override public boolean isPauseScreen() { return false; }

    private double hudLogicalX(double x) { return this.width / 2.0 + (x - this.width / 2.0) / Math.max(0.35, Config.hudScale); }
    private double hudLogicalY(double y) { return this.height / 2.0 + (y - this.height / 2.0) / Math.max(0.35, Config.hudScale); }
    private int panelLeft() { return (this.width - 340) / 2 + Config.dashboardX; }
    private int panelTop() { return Math.max(4, (this.height - 414) / 2 + Config.dashboardY); }
    private int hudLeft() { return Config.hudX < 0 ? this.width - 196 : Config.hudX; }
    private int arenaWidth() { return (int)(Math.min(this.width * 0.66, 580) * Config.arenaScale); }
    private int arenaHeight() { return (int)(Math.min(this.height * 0.68, 350) * Config.arenaScale); }
    private int arenaLeft() { return Config.arenaX < 0 ? (this.width - arenaWidth()) / 2 : Config.arenaX; }
    private int arenaTop() { return Config.arenaY < 0 ? (this.height - arenaHeight()) / 2 : Config.arenaY; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int sw = this.width, sh = this.height;
        g.fill(0, 0, sw, sh, 0xB8000000);
        g.fill(0, 0, sw, 3, 0xFFB46BFF);
        g.text(this.font, "POSITION " + target.name(), sw / 2 - 62, 18, 0xFFFFD76A, true);
        g.text(this.font, "Drag the highlighted preview. The other elements stay visible.", sw / 2 - 160, 36, 0xFFE5DDF0, false);
        drawPanel(g, target == Target.PANEL ? 0xE9100D1B : 0x70100D1B, target == Target.PANEL ? 0xFFB46BFF : 0x667653A5);
        drawArena(g, target == Target.ARENA ? 0xE90C0A16 : 0x650C0A16, target == Target.ARENA ? 0xFFB46BFF : 0x667653A5);
        drawHud(g, target == Target.HUD ? 0xF2100D1B : 0x70100D1B, target == Target.HUD ? 0xFFB46BFF : 0x667653A5);
        g.text(this.font, "PANEL " + Math.round(Config.dashboardScale * 100) + "%   •   ARENA " + Math.round(Config.arenaScale * 100) + "%   •   HUD " + Math.round(Config.hudScale * 100) + "%", 12, sh - 30, 0xFFCCCCCC, false);
        g.text(this.font, "ESC  •  SAVE AND RETURN TO DASHBOARD", 12, sh - 17, 0xFFFFD76A, false);
    }

    private void drawPanel(GuiGraphicsExtractor g, int fill, int edge) {
        double scale = Config.dashboardScale;
        int x = panelLeft() - (int)(10 * scale), y = panelTop() - (int)(8 * scale);
        int w = (int)(360 * scale), h = (int)(414 * scale);
        g.fill(x, y, x+w, y+h, fill);
        g.fill(x, y, x+w, y+3, edge);
        g.outline(x, y, w, h, edge);
        g.text(this.font, "✦ TWITCH GIVEAWAY DASHBOARD", x+12, y+14, target == Target.PANEL ? 0xFFCC9BFF : 0x99CC9BFF, true);
        g.text(this.font, "Twitch channel  •  Prize  •  Join time", x+12, y+38, 0xFFAAA0B8, false);
        g.text(this.font, "GAME SELECTION", x+12, y+72, 0xFFAAA0B8, false);
        g.text(this.font, "Start giveaway       Start game       Cancel", x+12, y+h-40, 0xFFAAA0B8, false);
        if (target == Target.PANEL) g.text(this.font, "DRAG PANEL", x+12, y+55, 0xFFFFD76A, true);
    }

    private void drawArena(GuiGraphicsExtractor g, int fill, int edge) {
        int x = (int)Math.round(this.width/2.0 + (arenaLeft()-this.width/2.0)*Config.hudScale);
        int y = (int)Math.round(this.height/2.0 + (arenaTop()-this.height/2.0)*Config.hudScale);
        int w = Math.max(70, (int)(arenaWidth()*Config.hudScale)), h = Math.max(55, (int)(arenaHeight()*Config.hudScale));
        g.fill(x-3, y-3, x+w+3, y+h+3, 0x553F2670);
        g.fill(x, y, x+w, y+h, fill);
        g.fill(x, y, x+w, 3, edge);
        g.outline(x, y, w, h, edge);
        g.text(this.font, "GAME ARENA  •  " + Session.I.gameName(), x+10, y+10, target == Target.ARENA ? 0xFFE8D9FF : 0x668E8E8E, false);
        for (int i=1;i<8;i++) g.fill(x+w*i/8, y+22, x+w*i/8+1, y+h-8, target == Target.ARENA ? 0x334F91B5 : 0x182F91B5);
        if (target == Target.ARENA) g.text(this.font, "DRAG ARENA", x+10, y+27, 0xFFFFD76A, true);
    }

    private void drawHud(GuiGraphicsExtractor g, int fill, int edge) {
        int x = (int)Math.round(this.width/2.0 + (hudLeft()-this.width/2.0)*Config.hudScale);
        int y = (int)Math.round(this.height/2.0 + (Config.hudY-this.height/2.0)*Config.hudScale);
        int w = (int)(188*Config.hudScale), h = (int)(66*Config.hudScale);
        g.fill(x-4, y-4, x+w+4, y+h+4, target == Target.HUD ? 0x663FCF91 : 0x333FCF91);
        g.fill(x, y, x+w, y+h, fill);
        g.fill(x, y, x+w, 3, edge);
        g.outline(x, y, w, h, edge);
        g.text(this.font, "✦ TWITCH GIVEAWAY", x+10, y+10, target == Target.HUD ? 0xFFCC9BFF : 0x77CC9BFF, true);
        g.text(this.font, "GAME  " + Session.I.gameName(), x+10, y+26, 0xFFE8D9FF, false);
        g.text(this.font, "VIEWERS JOINED  " + Session.I.joined(), x+10, y+42, 0xFF72DFFF, false);
        if (target == Target.HUD) g.text(this.font, "DRAG HUD", x+10, y+55, 0xFFFFD76A, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x(), my = event.y();
            if (target == Target.HUD) { mx = hudLogicalX(mx); my = hudLogicalY(my); }
            if (target == Target.PANEL) {
                double s = Config.dashboardScale;
                mx = panelLeft() + (mx-panelLeft())/s;
                my = panelTop() + (my-panelTop())/s;
            }
            int x, y, w, h;
            if (target == Target.PANEL) { x=panelLeft()-10; y=panelTop()-8; w=360; h=414; }
            else if (target == Target.ARENA) { mx=hudLogicalX(mx); my=hudLogicalY(my); x=arenaLeft(); y=arenaTop(); w=arenaWidth(); h=arenaHeight(); }
            else { x=hudLeft(); y=Config.hudY; w=196; h=74; }
            if (mx >= x-10 && mx <= x+w+10 && my >= y-10 && my <= y+h+10) {
                dragging=true; grabX=mx-x; grabY=my-y; return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging && event.button()==0) {
            double mx=event.x(), my=event.y();
            if (target==Target.HUD || target==Target.ARENA) { mx=hudLogicalX(mx); my=hudLogicalY(my); }
            if (target==Target.PANEL) {
                double s=Config.dashboardScale;
                mx=panelLeft()+(mx-panelLeft())/s; my=panelTop()+(my-panelTop())/s;
                Config.dashboardX=(int)(mx-grabX+10-(this.width-340)/2);
                Config.dashboardY=(int)(my-grabY+8-Math.max(4,(this.height-414)/2));
            } else if (target==Target.HUD) {
                Config.hudX=Math.max(0,Math.min(this.width-188,(int)(mx-grabX)));
                Config.hudY=Math.max(0,Math.min(this.height-74,(int)(my-grabY)));
            } else {
                Config.arenaX=Math.max(0,Math.min(this.width-arenaWidth(),(int)(mx-grabX)));
                Config.arenaY=Math.max(0,Math.min(this.height-arenaHeight(),(int)(my-grabY)));
            }
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button()==0 && dragging) { dragging=false; Config.save(); return true; }
        return super.mouseReleased(event);
    }

    @Override public void onClose() {
        Config.hudMoveMode=false;
        Config.save();
        this.minecraft.gui.setScreen(new DashboardScreen());
    }
}
