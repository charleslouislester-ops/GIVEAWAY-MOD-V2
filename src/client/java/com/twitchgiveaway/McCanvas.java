package com.twitchgiveaway;

import com.twitchgiveaway.core.Canvas;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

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
}
