package com.twitchgiveaway;

import com.twitchgiveaway.core.Config;
import com.twitchgiveaway.core.Session;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Full-screen dimmed editor for positioning the giveaway HUD. */
public final class HudPositionScreen extends Screen {
	private boolean dragging;
	private double grabX, grabY;

	public HudPositionScreen() {
		super(Component.literal("Position Giveaway HUD"));
	}

	@Override
	public boolean isPauseScreen() { return false; }

	private int panelWidth() { return 252; }
	private int panelHeight() {
		int visible = Math.min(8, Session.I.entrants().size());
		int listHeight = Math.max(visible, 1) * 16;
		return 32 + 53 + 29 + listHeight + 15 + 8;
	}
	private int hudX(int sw) { return Config.hudX == -1 ? sw - panelWidth() - 8 : Config.hudX; }
	private int hudY() { return Config.hudY; }
	private double logicalX(double x) { return this.width / 2.0 + (x - this.width / 2.0) / Math.max(0.35, Config.hudScale); }
	private double logicalY(double y) { return this.height / 2.0 + (y - this.height / 2.0) / Math.max(0.35, Config.hudScale); }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		int sw = this.width, sh = this.height;
		g.fill(0, 0, sw, sh, 0xB8000000);
		g.fill(0, 0, sw, 3, 0xFFB46BFF);
		g.text(this.font, "POSITION YOUR GIVEAWAY HUD", sw / 2 - 88, 24, 0xFFFFD76A, true);
		g.text(this.font, "Drag the full-size outline to position your panel. Press ESC when done.", sw / 2 - 185, 42, 0xFFE5DDF0, false);

		double scale = Math.max(0.35, Config.hudScale);
		int x = (int) Math.round(sw / 2.0 + (hudX(sw) - sw / 2.0) * scale);
		int y = (int) Math.round(sh / 2.0 + (hudY() - sh / 2.0) * scale);
		int w = (int) Math.round(panelWidth() * scale);
		int h = (int) Math.round(panelHeight() * scale);

		// This preview uses the real HUD's dimensions, including its current entrant-list height.
		g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0x6658D99A);
		g.fill(x, y, x + w, y + h, 0xF2100D1B);
		g.fill(x, y, x + w, y + 3, 0xFFB46BFF);
		g.fill(x, y + 3, x + 3, y + h, 0xFF7653A5);
		g.fill(x + w - 3, y + 3, x + w, y + h, 0xFF7653A5);
		g.fill(x, y + h - 3, x + w, y + h, 0xFF7653A5);

		int innerX = x + (int) Math.round(8 * scale);
		int textY = y + (int) Math.round(6 * scale);
		g.text(this.font, "✦ " + Config.giveawayTitle.toUpperCase(), innerX, textY, 0xFFCC9BFF, true);
		g.text(this.font, "GAME  " + Session.I.gameName() + "                              LIVE", innerX, y + (int) Math.round(23 * scale), 0xFFE8D9FF, false);
		int contentY = y + (int) Math.round(37 * scale);
		g.fill(innerX, contentY, x + w - (int) Math.round(8 * scale), contentY + Math.max(1, (int) Math.round(1 * scale)), 0xFF49345F);
		g.text(this.font, "00:30     Type in chat: !join YourIGN", innerX, contentY + (int) Math.round(7 * scale), 0xFFE8D9FF, false);
		g.text(this.font, "Prize: Giveaway prize", innerX, contentY + (int) Math.round(25 * scale), 0xFFCC9BFF, false);
		int rows = Math.max(1, Math.min(8, Session.I.entrants().size()));
		int rowY = contentY + (int) Math.round(47 * scale);
		for (int i = 0; i < rows; i++) {
			int ry = rowY + (int) Math.round(i * 16 * scale);
			if ((i & 1) == 1) g.fill(innerX, ry, x + w - (int) Math.round(8 * scale), ry + Math.max(1, (int) Math.round(16 * scale)), 0x332E2440);
			String entry = i < Session.I.entrants().size() ? Session.I.entrants().get(i) : "Viewer name";
			g.text(this.font, "■  " + entry, innerX + (int) Math.round(3 * scale), ry + (int) Math.round(4 * scale), 0xFFF0EAF8, false);
		}
		g.text(this.font, "FULL PANEL PREVIEW  •  " + Math.round(Config.hudScale * 100) + "%", 12, sh - 30, 0xFFCCCCCC, false);
		g.text(this.font, "ESC  •  RETURN TO DASHBOARD", 12, sh - 17, 0xFFFFD76A, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			double mx = logicalX(event.x()), my = logicalY(event.y());
			int x = hudX(this.width), y = hudY();
			if (mx >= x - 4 && mx <= x + panelWidth() + 4 && my >= y - 4 && my <= y + panelHeight() + 4) {
				dragging = true;
				grabX = mx - x;
				grabY = my - y;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (dragging && event.button() == 0) {
			double mx = logicalX(event.x()), my = logicalY(event.y());
			Config.hudX = Math.max(0, Math.min(this.width - panelWidth(), (int) (mx - grabX)));
			Config.hudY = Math.max(0, Math.min(this.height - panelHeight(), (int) (my - grabY)));
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == 0 && dragging) {
			dragging = false;
			Config.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		Config.hudMoveMode = false;
		Config.save();
		this.minecraft.gui.setScreen(new DashboardScreen());
	}
}
