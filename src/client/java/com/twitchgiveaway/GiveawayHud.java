package com.twitchgiveaway;

import com.twitchgiveaway.core.Canvas;
import com.twitchgiveaway.core.Config;
import com.twitchgiveaway.core.G;
import com.twitchgiveaway.core.Session;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.glfw.GLFW;

/** Top-right giveaway widget, join pop-ups, and the on-screen game arena. */
public final class GiveawayHud {
	private record Line(String text, int color) {}

	private static long lastNanos = System.nanoTime();
	private static boolean draggingHud;
	private static double hudGrabX, hudGrabY;

	private GiveawayHud() {}

	public static void register() {
		HudElementRegistry.attachElementBefore(
			VanillaHudElements.CHAT,
			Identifier.fromNamespaceAndPath(GiveawayMod.MOD_ID, "giveaway_hud"),
			GiveawayHud::extract
		);
	}

	private static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
		long nowN = System.nanoTime();
		double dt = Math.min(0.25, (nowN - lastNanos) / 1e9);
		lastNanos = nowN;

		Session s = Session.I;
		s.tick(dt);
		if (s.phase == Session.Phase.IDLE && !Config.hudMoveMode) return;

		Minecraft mc = Minecraft.getInstance();
		Canvas c = new McCanvas(g, mc.font);
		int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
		updateHudDrag(mc, sw, sh);

		var pose = g.pose();
		pose.pushMatrix();
		float scale = (float) Config.hudScale;
		pose.translate(sw / 2f, sh / 2f);
		pose.scale(scale, scale);
		pose.translate(-sw / 2f, -sh / 2f);
		if (s.phase == Session.Phase.PLAYING || s.phase == Session.Phase.WINNER) drawArena(c, s, sw, sh);
		int bottom = drawWidget(c, s, sw, sh);
		if (Config.hudMoveMode) { int hx = Config.hudX < 0 ? sw - 196 : Config.hudX; int hy = Config.hudY; c.outline(hx - 2, hy - 2, 192, 62, 0xFF55FF99); c.text("DRAG HUD", hx + 5, Math.max(0, hy - 13), 0xFF55FF99); }
		if (s.phase == Session.Phase.JOINING) drawJoinPopup(c, s, sw, bottom);
		pose.popMatrix();
	}


	private static void updateHudDrag(Minecraft mc, int sw, int sh) {
		if (!Config.hudMoveMode) { draggingHud = false; return; }
		long handle = mc.getWindow().getWindow();
		double[] cx = new double[1], cy = new double[1];
		GLFW.glfwGetCursorPos(handle, cx, cy);
		double screenX = cx[0] * sw / Math.max(1.0, mc.getWindow().getScreenWidth());
		double screenY = cy[0] * sh / Math.max(1.0, mc.getWindow().getScreenHeight());
		double scale = Math.max(0.35, Config.hudScale);
		double mx = sw / 2.0 + (screenX - sw / 2.0) / scale;
		double my = sh / 2.0 + (screenY - sh / 2.0) / scale;
		boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		int x = Config.hudX < 0 ? sw - 196 : Config.hudX;
		int y = Config.hudY;
		if (down && !draggingHud && mx >= x && mx <= x + 188 && my >= y && my <= y + 70) {
			draggingHud = true; hudGrabX = mx - x; hudGrabY = my - y;
		}
		if (down && draggingHud) {
			Config.hudX = Math.max(0, Math.min(sw - 188, (int) (mx - hudGrabX)));
			Config.hudY = Math.max(0, Math.min(sh - 70, (int) (my - hudGrabY)));
		} else if (!down && draggingHud) { draggingHud = false; Config.save(); }
	}

	// ---- top-right widget ----
	private static int drawWidget(Canvas c, Session s, int sw, int sh) {
		int w = 188, x = Config.hudX < 0 ? sw - w - 8 : Math.max(0, Math.min(sw - w, Config.hudX)), y = Math.max(0, Math.min( sh - 90, Config.hudY)), pad = 7;
		List<Line> lines = new ArrayList<>();
		if (s.phase == Session.Phase.IDLE) lines.add(new Line("✦ HUD POSITION EDIT", 0xFF72E6B2));
		String prize = s.prize.isEmpty() ? "" : G.cut(c, s.prize, w - 2 * pad - 52);
		lines.add(new Line(s.prize.isEmpty() ? "✦ TWITCH GIVEAWAY" : "✦ " + prize, 0xFFCC9BFF));
		lines.add(new Line("GAME  " + s.gameName(), 0xFFE8D9FF));
		switch (s.phase) {
			case JOINING -> {
				long left = s.msLeft();
				lines.add(new Line("ENTRIES CLOSE  " + G.clock(left), left < 10_000 ? 0xFFFF7777 : 0xFF72E6B2));
				lines.add(new Line("Type !join in Twitch chat", 0xFFBEB4CE));
				lines.add(new Line("VIEWERS JOINED  " + s.joined(), 0xFF72DFFF));
			}
			case PLAYING -> {
				lines.add(new Line("Players: " + s.game.status(), 0xFF55FFFF));
				lines.add(new Line("● ENTRIES CLOSED", 0xFFFFB76B));
			}
			case WINNER -> lines.add(new Line("WINNER: " + G.cut(c, String.valueOf(s.winnerName), w - 2 * pad - 60), 0xFF55FF55));
			default -> {}
		}
		int h = pad * 2 + lines.size() * 12 + 2;
		c.fill(x, y, x + w, y + h, 0xE9100D1B);
		c.fill(x, y, x + w, y + 2, 0xFFB46BFF);
		c.outline(x, y, w, h, 0xFF7653A5);
		int ty = y + pad;
		for (Line l : lines) {
			c.text(G.cut(c, l.text(), w - 2 * pad), x + pad, ty, l.color());
			ty += 12;
		}
		return y + h;
	}

	// ---- "NAME joined" pop-up under the widget; a new join simply replaces the old one ----
	private static void drawJoinPopup(Canvas c, Session s, int sw, int widgetBottom) {
		if (s.popupName == null) return;
		long left = s.popupUntil - System.currentTimeMillis();
		if (left <= 0) return;
		double a = Math.min(1.0, left / 400.0);
		String text = "+ " + s.popupName + " joined";
		int w = 188, x = Config.hudX < 0 ? sw - w - 8 : Math.max(0, Math.min(sw - w, Config.hudX)), y = widgetBottom + 5;
		c.fill(x, y, x + w, y + 16, G.alpha(0xFF1E3A1E, 0.85 * a));
		c.outline(x, y, w, 16, G.alpha(0xFF55FF55, a));
		c.text(G.cut(c, text, w - 10), x + 5, y + 4, G.alpha(0xFFFFFFFF, Math.max(0.2, a)));
	}

	// ---- game arena in the middle of the screen ----
	private static void drawArena(Canvas c, Session s, int sw, int sh) {
		int aw = (int) (Math.min(sw * 0.66, 580) * Config.arenaScale), ah = (int) (Math.min(sh * 0.68, 350) * Config.arenaScale);
		int ax = (sw - aw) / 2, ay = (sh - ah) / 2;
		c.fill(ax - 2, ay - 2, ax + aw + 2, ay + ah + 2, 0x553F2670);
		c.fill(ax, ay, ax + aw, ay + ah, 0xE90C0A16);
		c.fill(ax, ay, ax + aw, ay + 3, 0xFFB46BFF);
		c.outline(ax, ay, aw, ah, 0xFF7653A5);
		String title = s.gameName() + "  -  " + s.game.status();
		c.text(G.cut(c, title, aw - 16), ax + 8, ay + 7, 0xFFE7D5FF);
		s.game.render(c, ax + 6, ay + 20, aw - 12, ah - 26);

			long elapsed = Math.max(0, System.currentTimeMillis() - s.winnerStartMs);
			if (elapsed < 9000) {
				for (int i = 0; i < 34; i++) {
					double seed = i * 2.3999632297;
					int px = (int) ((sw * 0.5 + Math.sin(seed) * sw * 0.46 + Math.cos(elapsed / 420.0 + seed) * 20 + sw) % sw);
					int py = (int) ((elapsed / 18.0 + i * 23) % (sh + 30)) - 15;
					int color = switch (i % 4) { case 0 -> 0xFFFFD76A; case 1 -> 0xFFB98CFF; case 2 -> 0xFF75E6B3; default -> 0xFF72CFFF; };
					c.fill(px, py, px + 3, py + 6, color);
				}
			}
		if (s.phase == Session.Phase.WINNER) {
			String name = String.valueOf(s.winnerName);
			double reveal = Math.min(1.0, elapsed / 1800.0);
			float revealScale = (float) (0.72 + 0.28 * (reveal * reveal * (3 - 2 * reveal)));
			float scale = 2.5f * revealScale;
			int nameW = (int) (c.textWidth(name) * scale);
			int bw = Math.min(aw - 12, Math.max(nameW + 40, 220)), bh = s.prize.isEmpty() ? 116 : 132;
			int bx = ax + (aw - bw) / 2, by = ay + (ah - bh) / 2;
			int glow = (int) (0x35 + 0x45 * (0.5 + 0.5 * Math.sin(elapsed / 180.0)));
			c.fill(bx - 5, by - 5, bx + bw + 5, by + bh + 5, (glow << 24) | 0x00FFC8);
			c.fill(bx - 3, by - 3, bx + bw + 3, by + bh + 3, 0x66FFC857);
			c.fill(bx, by, bx + bw, by + bh, 0xF20D0A18);
			c.fill(bx, by, bx + bw, by + 3, 0xFFFFD76A);
			c.outline(bx, by, bw, bh, 0xFFFFD76A);
			String head = "WINNER";
			c.textScaled(head, bx + (bw - (int) (c.textWidth(head) * 1.5f)) / 2, by + 6, 0xFFFFD76A, 1.5f);
			double portraitProgress = Math.min(1.0, elapsed / 2800.0);
			int portraitSize = (int) (14 + 38 * (portraitProgress * portraitProgress * (3 - 2 * portraitProgress)));
			drawWinnerPortrait(c, name, bx + bw / 2, by + 48, portraitSize);
			if (nameW > bw - 12) scale = Math.max(1f, (bw - 12f) / c.textWidth(name));
			c.textScaled(name, bx + (bw - (int) (c.textWidth(name) * scale)) / 2, by + 78, G.colorFor(name), Math.min(1.25f, scale));
			if (!s.prize.isEmpty()) {
				String p = "Prize: " + G.cut(c, s.prize, bw - 30);
				c.text(p, bx + (bw - c.textWidth(p)) / 2, by + bh - 15, 0xFF79E6B4);
			}
		}
	}

	private static void drawWinnerPortrait(Canvas c, String name, int cx, int cy, int size) {
		int cell = Math.max(1, size / 8);
		int actual = cell * 8;
		int x = cx - actual / 2, y = cy - actual / 2;
		int hair = G.colorFor(name);
		int skin = 0xFFFFC58E;
		c.fill(x - 2, y - 2, x + actual + 2, y + actual + 2, 0xAA000000);
		for (int row = 0; row < 8; row++) {
			for (int col = 0; col < 8; col++) {
				int color = skin;
				if (row <= 1 || (row == 2 && (col <= 1 || col >= 6))) color = hair;
				if (row == 4 && (col == 2 || col == 5)) color = 0xFF25202A;
				if (row == 6 && col >= 3 && col <= 4) color = 0xFF8E4141;
				c.fill(x + col * cell, y + row * cell, x + (col + 1) * cell, y + (row + 1) * cell, color);
			}
		}
		c.outline(x - 1, y - 1, actual + 2, actual + 2, 0xFFFFD76A);
	}
}
