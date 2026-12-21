package com.twitchgiveaway;

import com.twitchgiveaway.core.Canvas;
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

/** Top-right giveaway widget, join pop-ups, and the on-screen game arena. */
public final class GiveawayHud {
	private record Line(String text, int color) {}

	private static long lastNanos = System.nanoTime();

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
		if (s.phase == Session.Phase.IDLE) return;

		Minecraft mc = Minecraft.getInstance();
		Canvas c = new McCanvas(g, mc.font);
		int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();

		if (s.phase == Session.Phase.PLAYING || s.phase == Session.Phase.WINNER) drawArena(c, s, sw, sh);
		int bottom = drawWidget(c, s, sw);
		if (s.phase == Session.Phase.JOINING) drawJoinPopup(c, s, sw, bottom);
	}

	// ---- top-right widget ----
	private static int drawWidget(Canvas c, Session s, int sw) {
		int w = 176, x = sw - w - 6, y = 6, pad = 5;
		List<Line> lines = new ArrayList<>();
		String prize = s.prize.isEmpty() ? "" : G.cut(c, s.prize, w - 2 * pad - 52);
		lines.add(new Line(s.prize.isEmpty() ? "GIVEAWAY" : "GIVEAWAY: " + prize, 0xFFFFD700));
		lines.add(new Line("Game: " + s.gameName(), 0xFFFFFFFF));
		switch (s.phase) {
			case JOINING -> {
				long left = s.msLeft();
				lines.add(new Line("Starts in " + G.clock(left), left < 10_000 ? 0xFFFF5555 : 0xFF55FF55));
				lines.add(new Line("Type !join in Twitch chat", 0xFFFFFFFF));
				lines.add(new Line("Joined: " + s.joined(), 0xFF55FFFF));
			}
			case PLAYING -> {
				lines.add(new Line("Players: " + s.game.status(), 0xFF55FFFF));
				lines.add(new Line("Game in progress...", 0xFFAAAAAA));
			}
			default -> {
				lines.add(new Line("WINNER: " + G.cut(c, String.valueOf(s.winnerName), w - 2 * pad - 60), 0xFF55FF55));
			}
		}
		int h = pad * 2 + lines.size() * 11 - 1;
		c.fill(x, y, x + w, y + h, 0xCC101018);
		c.outline(x, y, w, h, 0xFFFFD700);
		int ty = y + pad;
		for (Line l : lines) {
			c.text(G.cut(c, l.text(), w - 2 * pad), x + pad, ty, l.color());
			ty += 11;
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
		int w = 176, x = sw - w - 6, y = widgetBottom + 4;
		c.fill(x, y, x + w, y + 16, G.alpha(0xFF1E3A1E, 0.85 * a));
		c.outline(x, y, w, 16, G.alpha(0xFF55FF55, a));
		c.text(G.cut(c, text, w - 10), x + 5, y + 4, G.alpha(0xFFFFFFFF, Math.max(0.2, a)));
	}

	// ---- game arena in the middle of the screen ----
	private static void drawArena(Canvas c, Session s, int sw, int sh) {
		int aw = (int) Math.min(sw * 0.62, 520), ah = (int) Math.min(sh * 0.66, 330);
		int ax = (sw - aw) / 2, ay = (sh - ah) / 2;
		c.fill(ax, ay, ax + aw, ay + ah, 0xD90B0B12);
		c.outline(ax, ay, aw, ah, 0xFFFFD700);
		String title = s.gameName() + "  -  " + s.game.status();
		c.text(G.cut(c, title, aw - 12), ax + 6, ay + 5, 0xFFFFD700);
		s.game.render(c, ax + 4, ay + 18, aw - 8, ah - 22);

		if (s.phase == Session.Phase.WINNER) {
			String name = String.valueOf(s.winnerName);
			float scale = 2.5f;
			int nameW = (int) (c.textWidth(name) * scale);
			int bw = Math.min(aw - 12, Math.max(nameW + 40, 220)), bh = s.prize.isEmpty() ? 74 : 92;
			int bx = ax + (aw - bw) / 2, by = ay + (ah - bh) / 2;
			c.fill(bx, by, bx + bw, by + bh, 0xEE000000);
			c.outline(bx, by, bw, bh, 0xFFFFD700);
			String head = "WINNER";
			c.textScaled(head, bx + (bw - (int) (c.textWidth(head) * 1.5f)) / 2, by + 8, 0xFFFFD700, 1.5f);
			if (nameW > bw - 12) scale = Math.max(1f, (bw - 12f) / c.textWidth(name));
			c.textScaled(name, bx + (bw - (int) (c.textWidth(name) * scale)) / 2, by + 28, G.colorFor(name), scale);
			if (!s.prize.isEmpty()) {
				String p = "Prize: " + G.cut(c, s.prize, bw - 30);
				c.text(p, bx + (bw - c.textWidth(p)) / 2, by + bh - 16, 0xFF55FF55);
			}
		}
	}
}
