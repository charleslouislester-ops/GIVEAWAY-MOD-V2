package com.twitchgiveaway.core;

/** Tiny drawing surface so game logic never touches Minecraft classes. */
public interface Canvas {
	void fill(int x1, int y1, int x2, int y2, int argb);
	void outline(int x, int y, int w, int h, int argb);
	void text(String s, int x, int y, int argb);
	void textScaled(String s, int x, int y, int argb, float scale);
	int textWidth(String s);
	/** Draw a tiny pixel-art avatar using the entrant's cached Minecraft skin. */
	void playerPixelated(String name, int cx, int cy, int size, int fallbackColor);
	void pushCamera(float zoom, float focusX, float focusY, float centerX, float centerY);
	void popCamera();
}
