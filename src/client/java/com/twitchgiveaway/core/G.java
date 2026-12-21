package com.twitchgiveaway.core;

/** Small helpers shared by games and the HUD. */
public final class G {
	private G() {}

	public static int colorFor(String name) {
		int h = name.hashCode() * 0x9E3779B1;
		float hue = ((h >>> 8) & 0xFFFF) / 65535f;
		return hsv(hue, 0.55f, 1f);
	}

	public static int hsv(float h, float s, float v) {
		float r = 0, g = 0, b = 0;
		float hh = (h - (float) Math.floor(h)) * 6f;
		int i = (int) hh;
		float f = hh - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
		switch (i) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
	}

	public static int alpha(int argb, double a) {
		int al = (int) Math.max(0, Math.min(255, a * 255));
		return (argb & 0x00FFFFFF) | (al << 24);
	}

	public static double clamp(double v, double lo, double hi) {
		return v < lo ? lo : Math.min(v, hi);
	}

	public static String cut(Canvas c, String s, int maxWidth) {
		if (c.textWidth(s) <= maxWidth) return s;
		while (s.length() > 1 && c.textWidth(s + "..") > maxWidth) s = s.substring(0, s.length() - 1);
		return s + "..";
	}

	public static String clock(long ms) {
		long s = Math.max(0, (ms + 999) / 1000);
		return String.format("%02d:%02d", s / 60, s % 60);
	}
}
