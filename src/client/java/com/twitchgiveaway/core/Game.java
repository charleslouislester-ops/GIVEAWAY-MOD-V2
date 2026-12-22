package com.twitchgiveaway.core;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Random;

/**
 * Base class for all viewer games. Games are pure simulations: they get a list of names,
 * advance with a fixed time step and draw themselves through {@link Canvas}.
 */
public abstract class Game {
	public static final double STEP = 0.05;
	public static final double MAX_TIME = 110;

	public final String name;
	public final String desc;

	protected int n;
	protected String[] names;
	protected boolean[] alive;
	protected int aliveCount;
	protected double[] x, y, vx, vy;
	protected final Random rnd = new Random();
	protected double t;
	protected boolean done;
	protected String winner;
	protected int winnerIndex = -1;
	protected final ArrayDeque<String> feed = new ArrayDeque<>();
	private double acc;
	private int winnerFocusX = -1, winnerFocusY = -1;
	private long finishedAtMs;

	protected Game(String name, String desc) {
		this.name = name;
		this.desc = desc;
	}

	public final void start(List<String> list) {
		n = list.size();
		names = list.toArray(new String[0]);
		alive = new boolean[n];
		java.util.Arrays.fill(alive, true);
		aliveCount = n;
		x = new double[n];
		y = new double[n];
		vx = new double[n];
		vy = new double[n];
		t = 0;
		acc = 0;
		done = false;
		winner = null;
		winnerIndex = -1;
		winnerFocusX = winnerFocusY = -1;
		finishedAtMs = 0;
		feed.clear();
		if (n == 0) return;
		init();
		if (n == 1) finish(0);
	}

	protected void init() {}

	protected abstract void step(double dt);

	protected abstract void draw(Canvas c, int x, int y, int w, int h);

	protected boolean square() { return false; }

	/** Keep every entrant recognizable as a tiny full-body skin, even in crowded games. */
	protected final int avatarSize() {
		return n > 150 ? 8 : n > 60 ? 9 : n > 25 ? 11 : 13;
	}

	public String status() { return aliveCount + " left"; }

	public final boolean isDone() { return done; }

	public final String winner() { return winner; }

	public final int winnerIndex() { return winnerIndex; }

	public final void update(double dt) {
		if (done || n == 0) return;
		acc += Math.min(dt, 0.25);
		while (acc >= STEP && !done) {
			acc -= STEP;
			t += STEP;
			step(STEP);
		}
		if (!done && t > MAX_TIME) forceFinish();
	}

	public final void render(Canvas c, int rx, int ry, int rw, int rh) {
		if (n == 0) return;
		int feedH = 3 * 11 + 7;
		int ah = rh - feedH;
		c.fill(rx - 2, ry - 2, rx + rw + 2, ry + rh + 2, 0x332B75B9);
		c.fill(rx, ry, rx + rw, ry + rh, 0xAA100D1A);
		c.outline(rx, ry, rw, rh, 0xFF49345F);
		// A subtle animated arena grid gives every minigame a consistent, polished stage.
		for (int gx = 1; gx < 9; gx++) {
			int px = rx + rw * gx / 9;
			c.fill(px, ry + 2, px + 1, ry + ah, 0x283F91B5);
		}
		for (int gy = 1; gy < 6; gy++) {
			int py = ry + ah * gy / 6;
			c.fill(rx + 2, py, rx + rw - 2, py + 1, 0x283F91B5);
		}
		int sweepX = rx + 4 + (int) ((t * 34) % Math.max(1, rw - 8));
		c.fill(sweepX, ry + 3, Math.min(rx + rw - 4, sweepX + 2), ry + ah - 2, 0x183D9CFF);
		c.fill(rx + 2, ry + 2, rx + rw - 2, ry + 3, 0x887B55A5);
		c.fill(rx + 2, ry + ah - 2, rx + rw - 2, ry + ah - 1, 0x553F91B5);
		int dx, dy, dw, dh;
		if (square()) {
			int side = Math.min(rw - 8, ah - 4);
			dx = rx + (rw - side) / 2; dy = ry + (ah - side) / 2; dw = side; dh = side;
		} else {
			dx = rx + 4; dy = ry + 3; dw = rw - 8; dh = ah - 5;
		}
		boolean cameraZoom = done && winnerFocusX >= 0 && winnerFocusY >= 0;
		if (cameraZoom) {
			double progress = G.clamp((System.currentTimeMillis() - finishedAtMs) / 1800.0, 0, 1);
			double eased = 1.0 - Math.pow(1.0 - progress, 3.2);
			float zoom = (float) (1.0 + 1.35 * eased);
			c.pushCamera(zoom, winnerFocusX, winnerFocusY, dx + dw / 2f, dy + dh / 2f);
		}
		draw(c, dx, dy, dw, dh);
		if (cameraZoom) c.popCamera();
		int fy = ry + ah + 3;
		c.fill(rx + 4, fy - 1, rx + rw - 4, fy, 0xFF59436F);
		int i = 0, total = feed.size();
		for (String s : feed) {
			int shade = (i == total - 1) ? 0xFFE8D8FF : 0xFFAAA0B8;
			c.text(G.cut(c, s, rw - 12), rx + 6, fy + i * 11, shade);
			i++;
		}
	}

	// ---- helpers for subclasses ----

	protected void say(String s) {
		feed.addLast(s);
		while (feed.size() > 3) feed.removeFirst();
	}

	protected final void kill(int i, String why) {
		if (done || !alive[i] || aliveCount <= 1) return;
		alive[i] = false;
		aliveCount--;
		GameAudio.elimination();
		if (why != null) say(why);
		if (aliveCount == 1) {
			for (int k = 0; k < n; k++) if (alive[k]) { finish(k); break; }
		}
	}

	protected final void finish(int i) {
		if (done) return;
		done = true;
		winnerIndex = i;
		winner = names[i];
		finishedAtMs = System.currentTimeMillis();
		GameAudio.winner();
		say("WINNER: " + winner);
	}

	protected void forceFinish() {
		int[] pool = new int[n];
		int m = 0;
		for (int i = 0; i < n; i++) if (alive[i]) pool[m++] = i;
		finish(pool[rnd.nextInt(Math.max(1, m))]);
	}

	protected final int randomAlive() {
		if (aliveCount <= 0) return -1;
		int k = rnd.nextInt(aliveCount);
		for (int i = 0; i < n; i++) if (alive[i] && k-- == 0) return i;
		return -1;
	}

	protected final int col(int i) { return G.colorFor(names[i]); }

	protected final void dot(Canvas c, int cx, int cy, int s, int color) {
		dot(c, cx, cy, s, color, -1);
	}

	protected final void dot(Canvas c, int cx, int cy, int s, int color, int playerIndex) {
		int h = s / 2;
		if (playerIndex == winnerIndex && playerIndex >= 0) { winnerFocusX = cx; winnerFocusY = cy; }
		double pulse = 0.5 + 0.5 * Math.sin(t * 5.0 + cx * 0.013 + cy * 0.017);
		c.fill(cx - h - 4, cy - h - 4, cx - h + s + 4, cy - h + s + 4, G.alpha(color, 0.10 + pulse * 0.08));
		c.fill(cx - h - 2, cy - h - 2, cx - h + s + 2, cy - h + s + 2, G.alpha(color, 0.22 + pulse * 0.12));
		c.outline(cx - h - 1, cy - h - 1, s + 2, s + 2, G.alpha(color, 0.72 + pulse * 0.22));
		String playerName = playerIndex >= 0 && playerIndex < n ? names[playerIndex] : nameForColor(color);
		c.playerPixelated(playerName, cx, cy, Math.max(8, s), color);
		if (pulse > 0.88) c.fill(cx + h + 2, cy - h - 2, cx + h + 4, cy - h, 0xCCFFFFFF);
	}

	private String nameForColor(int color) {
		for (int i = 0; i < n; i++) if (col(i) == color) return names[i];
		return n > 0 ? names[0] : "Steve";
	}

	protected final void label(Canvas c, String s, int cx, int cy, int color) {
		c.text(s, cx - c.textWidth(s) / 2, cy, color);
	}

	protected final void panelBg(Canvas c, int x, int y, int w, int h, int color) {
		c.fill(x, y, x + w, y + h, color);
	}

	protected final void line(Canvas c, int x1, int y1, int x2, int y2, int color) {
		int steps = Math.max(2, (int) (Math.hypot(x2 - x1, y2 - y1) / 1.25));
		for (int k = 0; k <= steps; k++) {
			int px = x1 + (x2 - x1) * k / steps, py = y1 + (y2 - y1) * k / steps;
			c.fill(px - 1, py - 1, px + 3, py + 3, G.alpha(color, 0.22));
			c.fill(px, py, px + 2, py + 2, color);
		}
	}

	protected final void circle(Canvas c, int cx, int cy, int r, int color) {
		if (r < 2) return;
		int pts = Math.max(24, Math.min(160, r));
		for (int k = 0; k < pts; k++) {
			double a = 2 * Math.PI * k / pts;
			int px = cx + (int) Math.round(Math.cos(a) * r), py = cy + (int) Math.round(Math.sin(a) * r);
			c.fill(px, py, px + 2, py + 2, color);
		}
	}

	protected final double ease(double s) {
		s = G.clamp(s, 0, 1);
		double u = 1 - s;
		return 1 - u * u * u;
	}

	/** Index of the nearest alive player to point (px,py), excluding one index. */
	protected final int nearestAlive(double px, double py, int exclude) {
		int best = -1;
		double bd = Double.MAX_VALUE;
		for (int i = 0; i < n; i++) {
			if (!alive[i] || i == exclude) continue;
			double d = (x[i] - px) * (x[i] - px) + (y[i] - py) * (y[i] - py);
			if (d < bd) { bd = d; best = i; }
		}
		return best;
	}
}
