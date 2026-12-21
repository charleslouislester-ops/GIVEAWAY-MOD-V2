package com.twitchgiveaway;

import com.twitchgiveaway.core.Config;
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

	private int hudX(int sw) { return Config.hudX < 0 ? sw - 196 : Config.hudX; }
	private int hudY() { return Config.hudY; }
	private double logicalX(double x) { return this.width / 2.0 + (x - this.width / 2.0) / Math.max(0.35, Config.hudScale); }
	private double logicalY(double y) { return this.height / 2.0 + (y - this.height / 2.0) / Math.max(0.35, Config.hudScale); }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		int sw = this.width, sh = this.height;
		g.fill(0, 0, sw, sh, 0xB8000000);
		g.fill(0, 0, sw, 3, 0xFFB46BFF);
		g.text(this.font, "POSITION YOUR GIVEAWAY HUD", sw / 2 - 88, 24, 0xFFFFD76A, true);
		g.text(this.font, "Click and drag the HUD preview. Press ESC when you're done.", sw / 2 - 145, 42, 0xFFE5DDF0, false);

		double scale = Math.max(0.35, Config.hudScale);
		int x = (int) Math.round(sw / 2.0 + (hudX(sw) - sw / 2.0) * scale);
		int y = (int) Math.round(sh / 2.0 + (hudY() - sh / 2.0) * scale);
		int w = (int) Math.round(188 * scale), h = (int) Math.round(54 * scale);
		g.fill(x - 4, y - 4, x + w + 4, y + h + 4, 0x663FCF91);
		g.fill(x, y, x + w, y + h, 0xF2100D1B);
		g.fill(x, y, x + w, y + 3, 0xFFB46BFF);
		g.fill(x, y + 3, x + 3, y + h, 0xFF7653A5);
		g.fill(x + w - 3, y + 3, x + w, y + h, 0xFF7653A5);
		g.fill(x, y + h - 3, x + w, y + h, 0xFF7653A5);
		g.text(this.font, "✦ TWITCH GIVEAWAY", x + 10, y + 9, 0xFFCC9BFF, true);
		g.text(this.font, "GAME  " + com.twitchgiveaway.core.Session.I.gameName(), x + 10, y + 23, 0xFFE8D9FF, false);
		g.text(this.font, "DRAG TO MOVE", x + 10, y + 38, 0xFF72E6B2, false);

		g.text(this.font, "HUD SIZE: " + Math.round(Config.hudScale * 100) + "%", 12, sh - 30, 0xFFCCCCCC, false);
		g.text(this.font, "ESC  •  RETURN TO DASHBOARD", 12, sh - 17, 0xFFFFD76A, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			double mx = logicalX(event.x()), my = logicalY(event.y());
			int x = hudX(this.width), y = hudY();
			if (mx >= x - 8 && mx <= x + 196 && my >= y - 8 && my <= y + 62) {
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
			Config.hudX = Math.max(0, Math.min(this.width - 188, (int) (mx - grabX)));
			Config.hudY = Math.max(0, Math.min(this.height - 62, (int) (my - grabY)));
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
