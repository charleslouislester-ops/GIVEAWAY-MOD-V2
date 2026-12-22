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
		// The positioning screen draws its own clean preview; suppress the live HUD
		// and arena beneath it so no coloured overlay can cover the selected item.
		if (Config.hudMoveMode) return;
		if (s.phase == Session.Phase.IDLE) return;

		Minecraft mc = Minecraft.getInstance();
		Canvas c = new McCanvas(g, mc.font);
		int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();

		if (s.phase == Session.Phase.PLAYING || s.phase == Session.Phase.WINNER) {
			// Arena sizing is independent from the small HUD widget scale.
			drawArena(c, s, sw, sh);
		} else if (s.phase == Session.Phase.JOINING) {
			var pose = g.pose();
			pose.pushMatrix();
			float scale = (float) Config.hudScale;
			pose.translate(sw / 2f, sh / 2f);
			pose.scale(scale, scale);
			pose.translate(-sw / 2f, -sh / 2f);
			int bottom = drawWidget(c, s, sw, sh);
			drawJoinPopup(c, s, sw, bottom);
			pose.popMatrix();
		}
	}


	// ---- top-right widget ----
	private static int drawWidget(Canvas c, Session s, int sw, int sh) {
		int w = 252;
		int x = Config.hudX == -1 ? sw - w - 8 : Config.hudX;
		int y = Config.hudY;
		int pad = 8;
		List<String> entrants = s.entrants();
		int visible = Math.min(8, entrants.size());
		int headerH = 32, topH = 53, rowH = 16;
		int listH = Math.max(visible, 1) * rowH;
		int h = headerH + topH + 29 + listH + 15 + 8;

		c.fill(x - 2, y - 2, x + w + 2, y + h + 2, Config.lookPanel);
		c.fill(x, y, x + w, y + h, Config.lookBackground);
		c.fill(x, y, x + w, y + 2, Config.lookAccent);
		c.fill(x, y, x + 2, y + h, Config.lookAccent);
		c.outline(x, y, w, h, Config.lookAccent);

		c.fill(x + 2, y + 2, x + w - 2, y + headerH, Config.lookPanel);
		String title = G.cut(c, Config.giveawayTitle.toUpperCase(), w - 2 * pad);
		c.text(title, x + (w - c.textWidth(title)) / 2, y + 4, Config.lookText);
		String mode = G.cut(c, s.gameName(), w - 2 * pad - 58);
		String state = s.phase == Session.Phase.JOINING ? "LIVE" : s.phase == Session.Phase.PLAYING ? "PLAYING" : "WINNER";
		c.text(mode, x + pad, y + 18, 0xFFFFFFFF);
		c.text(state, x + w - pad - c.textWidth(state), y + 18, Config.lookAccent);

		int contentY = y + headerH + 5;
		long left = s.msLeft();
		String clock = s.phase == Session.Phase.JOINING ? G.clock(left) : s.phase == Session.Phase.PLAYING ? "LIVE" : "DONE";
		c.textScaled(clock, x + pad, contentY + 1, left < 10_000 && s.phase == Session.Phase.JOINING ? 0xFFFF8585 : 0xFFFFFFFF, 2.15f);
		c.text("Type in chat:", x + 112, contentY + 4, 0xFFD8CBEA);
		c.text("!join YourIGN", x + 112, contentY + 17, Config.lookAccent);
		c.text(s.phase == Session.Phase.JOINING ? "enter your Minecraft name" : "entries are closed", x + 112, contentY + 29, Config.lookText);

		int prizeY = contentY + topH - 2;
		String prize = s.prize.isEmpty() ? "Prize: Not set" : "Prize: " + G.cut(c, s.prize, 174);
		c.text(prize, x + pad, prizeY, Config.lookText);
		int barX = x + pad, barY = prizeY + 13, barW = w - pad * 2;
		c.fill(barX, barY, barX + barW, barY + 5, Config.lookPanel);
		int fillW = (int) Math.round(barW * s.joinProgress());
		if (fillW > 0) c.fill(barX, barY, barX + fillW, barY + 5, Config.lookAccent);
		c.fill(barX + Math.max(0, fillW - 1), barY - 1, barX + fillW + 1, barY + 6, Config.lookText);

		int listY = barY + 11;
		c.fill(x + 3, listY - 3, x + w - 3, listY + listH + 2, 0x55231B31);
		if (entrants.isEmpty()) {
			c.text("Waiting for viewers to join...", x + pad, listY + 3, Config.lookText);
		} else {
			int chance = Math.max(1, (int) Math.round(100.0 / entrants.size()));
			for (int i = 0; i < visible; i++) {
				int rowY = listY + i * rowH;
				if ((i & 1) == 1) c.fill(x + 4, rowY, x + w - 4, rowY + rowH, 0x332E2440);
				drawEntryHead(c, entrants.get(i), x + pad, rowY + 3);
				c.text(G.cut(c, entrants.get(i), 174), x + pad + 13, rowY + 4, 0xFFF0EAF8);
				String odds = chance + "%";
				c.text(odds, x + w - pad - c.textWidth(odds), rowY + 4, Config.lookText);
			}
		}
		int footerY = listY + listH + 4;
		String footer = entrants.size() > visible
			? "+" + (entrants.size() - visible) + " more  •  " + entrants.size() + " joined"
			: entrants.size() + " joined";
		c.text(footer, x + w - pad - c.textWidth(footer), footerY, Config.lookText);

		long flashLeft = s.endFlashUntilMs - System.currentTimeMillis();
		if (flashLeft > 0) {
			double pulse = 0.5 + 0.5 * Math.sin((1_000 - flashLeft) / 85.0);
			int alpha = (int) (0x35 + 0x55 * pulse);
			int red = (alpha << 24) | 0x00FF3030;
			c.fill(x - 3, y - 3, x + w + 3, y, red);
			c.fill(x - 3, y + h, x + w + 3, y + h + 3, red);
			c.fill(x - 3, y, x, y + h, red);
			c.fill(x + w, y, x + w + 3, y + h, red);
		}
		return y + h;
	}

	private static void drawEntryHead(Canvas c, String name, int x, int y) {
		int base = G.colorFor(name);
		int dark = (base & 0xFF000000) | ((((base >> 16) & 0xFF) / 2) << 16)
			| ((((base >> 8) & 0xFF) / 2) << 8) | ((base & 0xFF) / 2);
		c.fill(x, y, x + 8, y + 8, dark);
		c.fill(x + 1, y + 1, x + 7, y + 6, base);
		c.fill(x + 2, y + 3, x + 3, y + 4, 0xFF211A2B);
		c.fill(x + 5, y + 3, x + 6, y + 4, 0xFF211A2B);
		c.fill(x + 3, y + 6, x + 5, y + 7, 0xFF211A2B);
	}
	// ---- "NAME joined" pop-up under the widget; a new join simply replaces the old one ----
	private static void drawJoinPopup(Canvas c, Session s, int sw, int widgetBottom) {
		if (s.popupName == null) return;
		long left = s.popupUntil - System.currentTimeMillis();
		if (left <= 0) return;
		double a = Math.min(1.0, left / 400.0);
		String text = "+ " + s.popupName + " joined";
		int w = 188, x = Config.hudX == -1 ? sw - w - 8 : Config.hudX, y = widgetBottom + 5;
		c.fill(x, y, x + w, y + 16, G.alpha(0xFF1E3A1E, 0.85 * a));
		c.outline(x, y, w, 16, G.alpha(0xFF55FF55, a));
		c.text(G.cut(c, text, w - 10), x + 5, y + 4, G.alpha(0xFFFFFFFF, Math.max(0.2, a)));
	}

	// ---- game arena in the middle of the screen ----
	private static void drawArena(Canvas c, Session s, int sw, int sh) {
		// During a live game the arena becomes a true full-screen presentation;
		// the saved move-mode size and position remain available for previews.
		// Start at 86% of the screen; Arena + grows this to a true full-screen stage.
		int aw = Math.min(sw, (int) Math.round(sw * 0.86 * Config.arenaScale));
		int ah = Math.min(sh, (int) Math.round(sh * 0.86 * Config.arenaScale));
		int ax = (sw - aw) / 2, ay = (sh - ah) / 2;
		c.fill(0, 0, sw, sh, Config.lookBackground);\n\t\tc.fill(ax, ay, ax + aw, ay + ah, Config.lookBackground);
		// Animated sci-fi stage backdrop: fine grid, drifting stars and edge glow.
		long sceneMs = System.currentTimeMillis();
		double sceneT = sceneMs / 1000.0;
		for (int gx = 0; gx < aw; gx += 48) {
			c.fill(gx, 28, gx + 1, ah - 8, 0x163F91B5);
		}
		for (int gy = 36; gy < ah; gy += 48) {
			c.fill(0, gy, aw, gy + 1, 0x123F91B5);
		}
		for (int i = 0; i < 54; i++) {
			double seed = i * 2.3999632297;
			int px = (int) Math.floor((Math.sin(seed * 1.7) * 0.5 + 0.5) * Math.max(1, aw - 3));
			int py = 30 + (int) Math.floor((Math.cos(seed * 2.3) * 0.5 + 0.5) * Math.max(1, ah - 42));
			int twinkle = (int) (65 + 90 * (0.5 + 0.5 * Math.sin(sceneT * 1.8 + seed)));
			c.fill(px, py, px + 2, py + 2, (twinkle << 24) | 0x00A9DFFF);
		}
		c.fill(ax, ay, ax + aw, ay + 3, Config.lookAccent);
		c.fill(ax, ah - 3, ax + aw, ah, G.alpha(Config.lookAccent, 0.75));
		String title = s.gameName();
		String status = s.game.status().toUpperCase();
		c.fill(0, 3, aw, 27, 0xDD0D0A18);
		c.fill(10, 25, Math.min(aw - 10, c.textWidth(title) + 22), 27, Config.lookAccent);
		c.text(G.cut(c, title, aw - 190), 12, 9, Config.lookText);
		int statusW = c.textWidth(status);
		c.text(status, aw - statusW - 14, 9, Config.lookAccent);
		int liveX = aw - statusW - 27;
		int liveAlpha = (int) (150 + 105 * (0.5 + 0.5 * Math.sin(sceneT * 5.0)));
		c.fill(liveX - 8, 11, liveX - 3, 16, (liveAlpha << 24) | 0x0055FF99);
		// Corner brackets frame the playfield without covering the action.
		int bracket = Math.min(aw, ah) / 18;
		c.fill(5, 31, 7 + bracket, 33, Config.lookAccent);
		c.fill(5, 31, 7, 31 + bracket, Config.lookAccent);
		c.fill(aw - 7 - bracket, 31, aw - 5, 33, Config.lookAccent);
		c.fill(aw - 7, 31, aw - 5, 31 + bracket, Config.lookAccent);
		s.game.render(c, ax + 10, ay + 34, aw - 20, ah - 46);

			long elapsed = Math.max(0, System.currentTimeMillis() - s.winnerStartMs);
			if (elapsed < 9000) {
				for (int i = 0; i < 34; i++) {
					double seed = i * 2.3999632297;
					int px = (int) ((sw * 0.5 + Math.sin(seed) * sw * 0.46 + Math.cos(elapsed / 420.0 + seed) * 20 + sw) % sw);
					int py = (int) ((elapsed / 18.0 + i * 23) % (sh + 30)) - 15;
					int color = switch (i % 4) { case 0 -> 0xFFFFD76A; case 1 -> Config.lookAccent; case 2 -> 0xFF75E6B3; default -> Config.lookText; };
					c.fill(px, py, px + 3, py + 6, color);
				}
			}
		if (s.phase == Session.Phase.WINNER) {
			String name = String.valueOf(s.winnerName);
			double reveal = Math.min(1.0, elapsed / 2400.0);
			// Cinematic ease-out zoom: the winner card and name glide into focus
			// instead of popping onto the arena in a single frame.
			double eased = 1.0 - Math.pow(1.0 - reveal, 4.0);
			double overshoot = reveal >= 1.0 ? 1.0 : 1.0 + 0.055 * Math.sin(reveal * Math.PI);
			float revealScale = (float) (0.58 + 0.42 * eased);
			float scale = (float) (2.7 * revealScale * overshoot);
			int nameW = (int) (c.textWidth(name) * scale);
			int bw = Math.min(aw - 12, Math.max(nameW + 40, 220)), bh = s.prize.isEmpty() ? 116 : 132;
			int bx = ax + (aw - bw) / 2, by = ay + (ah - bh) / 2;
			int glow = (int) (0x35 + 0x45 * (0.5 + 0.5 * Math.sin(elapsed / 180.0)));
			c.fill(bx - 5, by - 5, bx + bw + 5, by + bh + 5, (glow << 24) | 0x00FFC8);
			c.fill(bx - 3, by - 3, bx + bw + 3, by + bh + 3, 0x66FFC857);
			c.fill(bx, by, bx + bw, by + bh, Config.lookBackground);
			c.fill(bx, by, bx + bw, by + 3, 0xFFFFD76A);
			c.outline(bx, by, bw, bh, 0xFFFFD76A);
			String head = "WINNER";
			c.textScaled(head, bx + (bw - (int) (c.textWidth(head) * 1.5f)) / 2, by + 6, 0xFFFFD76A, 1.5f);
			double portraitProgress = Math.min(1.0, elapsed / 3000.0);
			double portraitEase = 1.0 - Math.pow(1.0 - portraitProgress, 3.0);
			int portraitSize = (int) (10 + 46 * portraitEase);
			c.playerPixelated(name, bx + bw / 2, by + 48, Math.max(16, portraitSize), G.colorFor(name));
			if (nameW > bw - 12) scale = Math.max(1f, (bw - 12f) / c.textWidth(name));
			c.textScaled(name, bx + (bw - (int) (c.textWidth(name) * scale)) / 2, by + 78, G.colorFor(name), Math.min(1.25f, scale));
			if (!s.prize.isEmpty()) {
				String p = "Prize: " + G.cut(c, s.prize, bw - 30);
				c.text(p, bx + (bw - c.textWidth(p)) / 2, by + bh - 15, Config.lookAccent);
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
