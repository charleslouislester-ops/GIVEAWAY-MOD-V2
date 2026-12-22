package com.twitchgiveaway;

import com.twitchgiveaway.core.Canvas;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;
import com.twitchgiveaway.core.SkinPixels;

/** Bridges the game code's Canvas to Minecraft's GUI drawing. */
public final class McCanvas implements Canvas {
	private final GuiGraphicsExtractor g;
	private final Font font;

	public McCanvas(GuiGraphicsExtractor g, Font font) {
		this.g = g;
		this.font = font;
	}

	@Override public void fill(int x1, int y1, int x2, int y2, int argb) { g.fill(x1, y1, x2, y2, argb); }

	@Override public void outline(int x, int y, int w, int h, int argb) { g.outline(x, y, w, h, argb); }

	@Override public void text(String s, int x, int y, int argb) { g.text(font, s, x, y, argb, true); }

	@Override public void textScaled(String s, int x, int y, int argb, float scale) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(scale, scale);
		g.text(font, s, 0, 0, argb, true);
		pose.popMatrix();
	}

	@Override public int textWidth(String s) { return font.width(s); }

	@Override public void pushCamera(float zoom, float focusX, float focusY, float centerX, float centerY) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(centerX, centerY);
		pose.scale(zoom, zoom);
		pose.translate(-focusX, -focusY);
	}

	@Override public void popCamera() { g.pose().popMatrix(); }

	@Override public void playerPixelated(String name, int cx, int cy, int size, int fallbackColor) {
		int[] pixels = SkinPixels.pixels(name);
		int width = Math.max(8, size);
		int height = Math.max(16, size * 2);
		int left = cx - width / 2, top = cy - height / 2;
		for (int py = 0; py < 32; py++) {
			int y1 = top + py * height / 32;
			int y2 = top + (py + 1) * height / 32;
			if (y2 <= y1) y2 = y1 + 1;
			for (int px = 0; px < 16; px++) {
				int x1 = left + px * width / 16;
				int x2 = left + (px + 1) * width / 16;
				if (x2 <= x1) x2 = x1 + 1;
				int color = pixels == null ? SkinPixels.placeholderColor(name, px, py, fallbackColor) : pixels[py * 16 + px];
				if ((color >>> 24) != 0) g.fill(x1, y1, x2, y2, color);
			}
		}
	}
}
