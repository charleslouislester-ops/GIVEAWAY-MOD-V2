package com.twitchgiveaway.games;

import com.twitchgiveaway.core.Canvas;
import com.twitchgiveaway.core.G;
import com.twitchgiveaway.core.Game;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The 15 viewer games. Index order here is the order shown on the dashboard. */
public final class Games {
	private Games() {}

	public static final List<Supplier<Game>> ALL = List.of(
		Race::new, BattleRoyale::new, ShrinkingZone::new, NameWheel::new, NameReel::new,
		Sumo::new, FloorIsLava::new, MeteorRain::new, Bracket::new, LuckyNumber::new,
		HotPotato::new, TreasureHunt::new, DiceDuel::new, LaserSweep::new, RedLightGreenLight::new
	);

	public static Game create(int index) {
		return ALL.get(Math.floorMod(index, ALL.size())).get();
	}

	public static String nameOf(int index) {
		return create(index).name;
	}

	// ------------------------------------------------------------------ 1
	public static final class Race extends Game {
		private double[] p, sp, until;

		public Race() { super("Dot Race", "Everyone sprints to the finish line. First across wins."); }

		@Override protected void init() {
			p = new double[n]; sp = new double[n]; until = new double[n];
			for (int i = 0; i < n; i++) y[i] = 0.08 + 0.84 * (i + 0.5) / n;
		}

		@Override protected void step(double dt) {
			int lead = 0;
			for (int i = 0; i < n; i++) {
				if (t >= until[i]) {
					sp[i] = (1 / 32.0) * (0.2 + rnd.nextDouble() * 1.8);
					until[i] = t + 0.4 + rnd.nextDouble() * 1.2;
				}
				p[i] += sp[i] * dt;
				if (p[i] > p[lead]) lead = i;
			}
			if (p[lead] >= 1) finish(lead);
		}

		private int[] top3() {
			int a = -1, b = -1, c = -1;
			for (int i = 0; i < n; i++) {
				if (a < 0 || p[i] > p[a]) { c = b; b = a; a = i; }
				else if (b < 0 || p[i] > p[b]) { c = b; b = i; }
				else if (c < 0 || p[i] > p[c]) c = i;
			}
			return new int[] {a, b, c};
		}

		@Override public String status() { int[] t3 = top3(); return "Leader: " + names[t3[0]]; }

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int left = rx + 10, right = rx + rw - 14;
			c.fill(left, ry + 2, left + 2, ry + rh - 2, 0xFF888888);
			for (int k = 0; k < rh - 4; k += 8) c.fill(right, ry + 2 + k, right + 4, ry + 6 + k, (k / 8) % 2 == 0 ? 0xFFFFFFFF : 0xFF222222);
			int size = n > 150 ? 2 : n > 60 ? 3 : n > 25 ? 4 : 6;
			for (int i = 0; i < n; i++) {
				dot(c, left + (int) (p[i] * (right - left)), ry + 6 + (int) (y[i] * (rh - 12)), size, col(i), i);
			}
			int[] t3 = top3();
			for (int k = 2; k >= 0; k--) {
				int i = t3[k];
				if (i < 0) continue;
				int px = left + (int) (p[i] * (right - left)), py = ry + 6 + (int) (y[i] * (rh - 12));
				dot(c, px, py, size + 2, k == 0 ? 0xFFFFD700 : 0xFFFFFFFF, i);
				String s = (k + 1) + ". " + names[i];
				int tx = Math.min(px + 6, rx + rw - c.textWidth(s) - 4);
				c.text(s, tx, Math.max(ry, py - 4), k == 0 ? 0xFFFFD700 : 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 2
	public static final class BattleRoyale extends Game {
		private double fightAcc;
		private final List<double[]> flashes = new ArrayList<>();

		public BattleRoyale() { super("Battle Royale", "Everyone fights at random. Last one standing wins."); }

		@Override protected void init() {
			fightAcc = 0; flashes.clear();
			for (int i = 0; i < n; i++) {
				x[i] = 0.05 + 0.9 * rnd.nextDouble(); y[i] = 0.05 + 0.9 * rnd.nextDouble();
				double a = rnd.nextDouble() * 6.283;
				vx[i] = Math.cos(a) * 0.05; vy[i] = Math.sin(a) * 0.05;
			}
		}

		@Override protected void step(double dt) {
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				vx[i] += (rnd.nextDouble() - 0.5) * 0.06; vy[i] += (rnd.nextDouble() - 0.5) * 0.06;
				vx[i] = G.clamp(vx[i], -0.12, 0.12); vy[i] = G.clamp(vy[i], -0.12, 0.12);
				x[i] += vx[i] * dt; y[i] += vy[i] * dt;
				if (x[i] < 0.03 || x[i] > 0.97) { vx[i] = -vx[i]; x[i] = G.clamp(x[i], 0.03, 0.97); }
				if (y[i] < 0.05 || y[i] > 0.95) { vy[i] = -vy[i]; y[i] = G.clamp(y[i], 0.05, 0.95); }
			}
			fightAcc += Math.max(0.6, (n - 1) / 35.0) * dt;
			while (fightAcc >= 1 && !done) {
				fightAcc -= 1;
				int a = randomAlive();
				int b = a < 0 ? -1 : nearestAlive(x[a], y[a], a);
				if (b < 0) break;
				boolean aWins = rnd.nextBoolean();
				int w = aWins ? a : b, l = aWins ? b : a;
				flashes.add(new double[] {x[a], y[a], x[b], y[b], t + 0.4});
				kill(l, names[w] + " eliminated " + names[l]);
			}
			flashes.removeIf(f -> f[4] < t);
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			for (double[] f : flashes) {
				int x1 = rx + (int) (f[0] * rw), y1 = ry + (int) (f[1] * rh);
				int x2 = rx + (int) (f[2] * rw), y2 = ry + (int) (f[3] * rh);
				line(c, x1, y1, x2, y2, 0x44FF315F);
				line(c, x1, y1, x2, y2, 0xAAFF315F);
				circle(c, x1, y1, 5, 0xFFFFB0C0); circle(c, x2, y2, 5, 0xFFFFB0C0);
			}
			int size = aliveCount > 150 ? 3 : aliveCount > 40 ? 5 : 7;
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				int px = rx + (int) (x[i] * rw), py = ry + (int) (y[i] * rh);
				dot(c, px, py, size, col(i), i);
				if (aliveCount <= 25) label(c, names[i], px, py - 11, 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 3
	public static final class ShrinkingZone extends Game {
		private double[] pull;
		private static final double T = 38;

		public ShrinkingZone() { super("Shrinking Zone", "The safe circle shrinks. Stay inside or you are out."); }

		private double radius() { return 0.46 * (1 - t / T) + 0.03; }

		@Override protected boolean square() { return true; }

		@Override protected void init() {
			pull = new double[n];
			for (int i = 0; i < n; i++) {
				double a = rnd.nextDouble() * 6.283, r = 0.1 + 0.38 * Math.sqrt(rnd.nextDouble());
				x[i] = 0.5 + Math.cos(a) * r; y[i] = 0.5 + Math.sin(a) * r;
				pull[i] = 0.05 + rnd.nextDouble() * 0.35;
			}
		}

		@Override protected void step(double dt) {
			double r = radius();
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				double dx = 0.5 - x[i], dy = 0.5 - y[i];
				vx[i] = vx[i] * 0.85 + dx * pull[i] * 0.4 + (rnd.nextDouble() - 0.5) * 0.12;
				vy[i] = vy[i] * 0.85 + dy * pull[i] * 0.4 + (rnd.nextDouble() - 0.5) * 0.12;
				x[i] += vx[i] * dt * 3; y[i] += vy[i] * dt * 3;
				double d = Math.hypot(x[i] - 0.5, y[i] - 0.5);
				if (t > 3 && d > r) kill(i, names[i] + " left the zone");
			}
			if (!done && t >= T) {
				int best = -1; double bd = 9;
				for (int i = 0; i < n; i++) if (alive[i]) { double d = Math.hypot(x[i] - 0.5, y[i] - 0.5); if (d < bd) { bd = d; best = i; } }
				if (best >= 0) finish(best);
			}
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			circle(c, rx + rw / 2, ry + rh / 2, (int) (radius() * rw), 0xFF55AAFF);
			int size = aliveCount > 150 ? 3 : aliveCount > 40 ? 5 : 7;
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				int px = rx + (int) (x[i] * rw), py = ry + (int) (y[i] * rh);
				dot(c, px, py, size, col(i), i);
				if (aliveCount <= 25) label(c, names[i], px, py - 11, 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 4
	public static final class NameWheel extends Game {
		private static final double T = 9;
		private int[] slice;
		private int win;
		private double endAngle;

		public NameWheel() { super("Name Wheel", "A wheel of names spins and slows down. The pointer picks the winner."); }

		@Override protected boolean square() { return true; }

		@Override protected void init() {
			win = rnd.nextInt(n);
			int m = Math.min(n, 14);
			List<Integer> others = new ArrayList<>();
			for (int i = 0; i < n; i++) if (i != win) others.add(i);
			java.util.Collections.shuffle(others, rnd);
			List<Integer> pick = new ArrayList<>(others.subList(0, m - 1));
			pick.add(rnd.nextInt(pick.size() + 1), win);
			slice = new int[m];
			int kw = 0;
			for (int k = 0; k < m; k++) { slice[k] = pick.get(k); if (slice[k] == win) kw = k; }
			endAngle = 2 * Math.PI * 6 - 2 * Math.PI * kw / m;
		}

		@Override protected void step(double dt) {
			if (t >= T + 1.2) finish(win);
		}

		@Override public String status() { return "Spinning..."; }

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int cx = rx + rw / 2, cy = ry + rh / 2, m = slice.length;
			double theta = endAngle * ease(t / T);
			int R = (int) (rw * 0.36);
			circle(c, cx, cy, R, 0xFF777777);
			int nearest = 0; double nd = 9;
			double[] ang = new double[m];
			for (int k = 0; k < m; k++) {
				ang[k] = theta + 2 * Math.PI * k / m - Math.PI / 2;
				double dd = Math.abs(Math.atan2(Math.sin(ang[k] + Math.PI / 2), Math.cos(ang[k] + Math.PI / 2)));
				if (dd < nd) { nd = dd; nearest = k; }
			}
			for (int k = 0; k < m; k++) {
				int px = cx + (int) (Math.cos(ang[k]) * R), py = cy + (int) (Math.sin(ang[k]) * R);
				boolean hot = k == nearest;
				dot(c, px, py, hot ? 8 : 5, col(slice[k]), slice[k]);
				String s = names[slice[k]];
				int tw = c.textWidth(s);
				int tx = Math.cos(ang[k]) >= 0 ? px + 8 : px - 8 - tw;
				c.text(s, tx, py - 4, hot ? 0xFFFFD700 : 0xFFDDDDDD);
			}
			label(c, "v", cx, cy - R - 16, 0xFFFFD700);
			label(c, names[slice[nearest]], cx, cy - 4, 0xFFFFFFFF);
		}
	}

	// ------------------------------------------------------------------ 5
	public static final class NameReel extends Game {
		private static final double T = 8;
		private static final int LEN = 50;
		private int[] reel;

		public NameReel() { super("Name Reel", "A slot-machine reel of names slows down on the winner."); }

		@Override protected void init() {
			reel = new int[LEN];
			for (int k = 0; k < LEN; k++) reel[k] = rnd.nextInt(n);
			reel[LEN - 1] = rnd.nextInt(n);
		}

		@Override protected void step(double dt) {
			if (t >= T + 1.2) finish(reel[LEN - 1]);
		}

		@Override public String status() { return "Spinning..."; }

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			double pos = (LEN - 1) * ease(t / T);
			int center = (int) Math.floor(pos + 0.5);
			double frac = pos - center;
			int rowH = Math.max(14, rh / 6);
			int cy = ry + rh / 2;
			c.fill(rx + rw / 6, cy - rowH / 2, rx + rw - rw / 6, cy + rowH / 2, 0x66FFD700);
			for (int d = -2; d <= 2; d++) {
				int idx = center + d;
				if (idx < 0 || idx >= LEN) continue;
				int yy = cy + (int) ((d - frac) * rowH) - 4;
				double fade = 1 - Math.abs(d - frac) / 3.0;
				boolean mid = Math.abs(d - frac) < 0.5;
				String s = names[reel[idx]];
				label(c, s, rx + rw / 2, yy, G.alpha(mid ? 0xFFFFFF55 : 0xFFFFFFFF, Math.max(0.15, fade)));
			}
		}
	}

	// ------------------------------------------------------------------ 6
	public static final class Sumo extends Game {
		private int[] target;

		public Sumo() { super("Sumo Ring", "Everyone bumps everyone. Fall off the ring and you are out."); }

		@Override protected boolean square() { return true; }

		private double ringR() { return t < 8 ? 0.46 : Math.max(0.12, 0.46 - 0.011 * (t - 8)); }

		@Override protected void init() {
			target = new int[n];
			for (int i = 0; i < n; i++) {
				double a = rnd.nextDouble() * 6.283, r = 0.38 * Math.sqrt(rnd.nextDouble());
				x[i] = 0.5 + Math.cos(a) * r; y[i] = 0.5 + Math.sin(a) * r;
				target[i] = rnd.nextInt(n);
			}
		}

		@Override protected void step(double dt) {
			double ringR = ringR();
			double minD = Math.max(0.012, Math.min(0.04, 0.8 / Math.sqrt(Math.max(1, n)) * 0.2));
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				if (rnd.nextDouble() < dt) target[i] = rnd.nextInt(n);
				int tg = target[i];
				if (tg != i && alive[tg]) {
					double dx = x[tg] - x[i], dy = y[tg] - y[i], d = Math.max(0.001, Math.hypot(dx, dy));
					vx[i] += dx / d * 0.1; vy[i] += dy / d * 0.1;
				}
				vx[i] += (rnd.nextDouble() - 0.5) * 0.06; vy[i] += (rnd.nextDouble() - 0.5) * 0.06;
			}
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				for (int j = i + 1; j < n; j++) {
					if (!alive[j]) continue;
					double dx = x[j] - x[i], dy = y[j] - y[i];
					if (Math.abs(dx) > minD || Math.abs(dy) > minD) continue;
					double d = Math.hypot(dx, dy);
					if (d >= minD || d < 1e-6) continue;
					double nx = dx / d, ny = dy / d, push = 0.35 + rnd.nextDouble() * 0.3;
					vx[i] -= nx * push; vy[i] -= ny * push; vx[j] += nx * push; vy[j] += ny * push;
				}
			}
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				vx[i] *= 0.9; vy[i] *= 0.9;
				double sp = Math.hypot(vx[i], vy[i]);
				if (sp > 0.5) { vx[i] *= 0.5 / sp; vy[i] *= 0.5 / sp; }
				x[i] += vx[i] * dt; y[i] += vy[i] * dt;
				if (Math.hypot(x[i] - 0.5, y[i] - 0.5) > ringR) kill(i, names[i] + " fell off the ring");
			}
			if (!done && t > 45) {
				int best = -1; double bd = 9;
				for (int i = 0; i < n; i++) if (alive[i]) { double d = Math.hypot(x[i] - 0.5, y[i] - 0.5); if (d < bd) { bd = d; best = i; } }
				if (best >= 0) finish(best);
			}
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			circle(c, rx + rw / 2, ry + rh / 2, (int) (ringR() * rw), 0xFFFFAA55);
			int size = aliveCount > 150 ? 3 : aliveCount > 40 ? 5 : 8;
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				int px = rx + (int) (x[i] * rw), py = ry + (int) (y[i] * rh);
				dot(c, px, py, size, col(i), i);
				if (aliveCount <= 20) label(c, names[i], px, py - 12, 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 7
	public static final class FloorIsLava extends Game {
		private static final double T = 38;
		private double[] rate, ceil;

		public FloorIsLava() { super("Floor Is Lava", "Lava rises from the bottom. Climb or burn."); }

		private double lavaY() { return 1 - t / T; }

		@Override protected void init() {
			rate = new double[n]; ceil = new double[n];
			for (int i = 0; i < n; i++) {
				x[i] = 0.04 + 0.92 * (i + 0.5) / n; y[i] = 0.55 + 0.4 * rnd.nextDouble();
				rate[i] = 0.3 + rnd.nextDouble() * 1.2; ceil[i] = 0.04 + rnd.nextDouble() * 0.1;
			}
		}

		@Override protected void step(double dt) {
			double lava = lavaY();
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				if (rnd.nextDouble() < rate[i] * dt) y[i] = Math.max(ceil[i], y[i] - (0.02 + rnd.nextDouble() * 0.05));
				if (y[i] >= lava) kill(i, names[i] + " burned");
			}
			if (!done && t >= T) {
				int best = -1;
				for (int i = 0; i < n; i++) if (alive[i] && (best < 0 || y[i] < y[best] || (y[i] == y[best] && rnd.nextBoolean()))) best = i;
				if (best >= 0) finish(best);
			}
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int ly = ry + (int) (lavaY() * rh);
			c.fill(rx, ly, rx + rw, ry + rh, 0xAAFF4400);
			c.fill(rx, ly, rx + rw, Math.min(ry + rh, ly + 2), 0xFFFFAA00);
			int size = aliveCount > 150 ? 3 : aliveCount > 40 ? 5 : 7;
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				int px = rx + (int) (x[i] * rw), py = ry + (int) (y[i] * rh);
				dot(c, px, py, size, col(i), i);
				if (aliveCount <= 15) label(c, names[i], px, py - 11, 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 8
	public static final class MeteorRain extends Game {
		private static final double FALL = 1.0;
		private double spawnAcc;
		private final List<double[]> rocks = new ArrayList<>(); // target, landX, impactT, dodge(0/1), startT

		public MeteorRain() { super("Meteor Rain", "Meteors fall on random players. Dodge and survive."); }

		@Override protected void init() {
			spawnAcc = 0; rocks.clear();
			for (int i = 0; i < n; i++) { x[i] = 0.03 + 0.94 * rnd.nextDouble(); y[i] = 0.72 + 0.23 * rnd.nextDouble(); }
		}

		@Override protected void step(double dt) {
			double dodgeP = G.clamp(0.6 - 0.5 * (t / 35), 0.08, 0.6);
			spawnAcc += Math.max(1.2, (n - 1) / 14.0) * dt;
			int spawned = 0;
			while (spawnAcc >= 1 && spawned < 40) {
				spawnAcc -= 1; spawned++;
				int tg = randomAlive();
				if (tg < 0) break;
				boolean dodge = rnd.nextDouble() < dodgeP;
				double lx = dodge ? G.clamp(x[tg] + (rnd.nextBoolean() ? 1 : -1) * (0.04 + rnd.nextDouble() * 0.05), 0, 1) : x[tg];
				rocks.add(new double[] {tg, lx, t + FALL, dodge ? 1 : 0, t});
			}
			for (int k = rocks.size() - 1; k >= 0; k--) {
				double[] r = rocks.get(k);
				if (r[2] <= t) {
					if (r[3] == 0) kill((int) r[0], names[(int) r[0]] + " got hit");
					rocks.remove(k);
				}
			}
			for (int i = 0; i < n; i++) if (alive[i] && rnd.nextDouble() < 0.5 * dt) x[i] = G.clamp(x[i] + (rnd.nextDouble() - 0.5) * 0.03, 0.02, 0.98);
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			c.fill(rx, ry + (int) (0.97 * rh), rx + rw, ry + rh, 0xFF553322);
			for (double[] r : rocks) {
				double age = (t - r[4]) / FALL;
				int px = rx + (int) (r[1] * rw);
				c.fill(px - 4, ry + (int) (0.96 * rh), px + 4, ry + (int) (0.97 * rh) + 1, 0xFFFF3333);
				int py = ry + (int) (G.clamp(age, 0, 1) * 0.95 * rh);
				circle(c, px, py, 7, 0x44FF5500);
				c.fill(px - 4, py - 4, px + 4, py + 4, 0xFFFF8800);
				c.fill(px - 2, py - 2, px + 2, py + 2, 0xFFFFE7A0);
				line(c, px, py - 22, px, py - 5, 0x99FFCC00);
			}
			int size = aliveCount > 150 ? 3 : aliveCount > 40 ? 5 : 7;
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				int px = rx + (int) (x[i] * rw), py = ry + (int) (y[i] * rh);
				dot(c, px, py, size, col(i), i);
				if (aliveCount <= 14) label(c, names[i], px, py - 11, 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 9
	public static final class Bracket extends Game {
		private List<Integer> cur, next;
		private int mi, round, lastA = -1, lastB = -1, lastW = -1;
		private double mt, d;

		public Bracket() { super("Tournament", "Random 1v1 knockout rounds until one champion remains."); }

		@Override protected void init() {
			cur = new ArrayList<>(); next = new ArrayList<>();
			for (int i = 0; i < n; i++) cur.add(i);
			java.util.Collections.shuffle(cur, rnd);
			mi = 0; mt = 0; round = 1; lastA = lastB = lastW = -1;
			d = G.clamp(34.0 / Math.max(1, n - 1), 0.12, 2.2);
		}

		@Override protected void step(double dt) {
			mt += dt;
			if (mt < d) return;
			mt = 0;
			if (mi + 1 < cur.size()) {
				int a = cur.get(mi), b = cur.get(mi + 1);
				boolean aw = rnd.nextBoolean();
				int w = aw ? a : b, l = aw ? b : a;
				next.add(w); lastA = a; lastB = b; lastW = w; mi += 2;
				kill(l, names[w] + " beat " + names[l]);
			} else if (mi < cur.size()) {
				next.add(cur.get(mi)); mi++;
			}
			if (!done && mi >= cur.size()) {
				cur = next; next = new ArrayList<>(); mi = 0; round++;
			}
		}

		@Override public String status() { return "Round " + round + " - " + aliveCount + " left"; }

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int cx = rx + rw / 2;
			label(c, "ROUND " + round + "   -   " + aliveCount + " players left", cx, ry + 6, 0xFFAAAAAA);
			if (lastA >= 0) {
				int my = ry + rh / 2 - 12;
				String a = names[lastA], b = names[lastB];
				c.text(a, cx - 20 - c.textWidth(a), my, lastW == lastA ? 0xFFFFD700 : 0xFF888888);
				label(c, "vs", cx, my, 0xFFFFFFFF);
				c.text(b, cx + 20, my, lastW == lastB ? 0xFFFFD700 : 0xFF888888);
				label(c, "-> " + names[lastW], cx, my + 16, 0xFF55FF55);
			}
			if (aliveCount <= 16) {
				int col = 0;
				for (int i = 0; i < n; i++) {
					if (!alive[i]) continue;
					c.text(names[i], rx + 8 + (col % 4) * (rw / 4), ry + rh - 40 + (col / 4) * 10, col(i));
					col++;
				}
			}
		}
	}

	// ------------------------------------------------------------------ 10
	public static final class LuckyNumber extends Game {
		private int target, revealed;
		private int[] guess;
		private double rt, interval;

		public LuckyNumber() { super("Lucky Number", "Everyone gets a random number. Closest to the target wins."); }

		@Override protected void init() {
			target = 1 + rnd.nextInt(1000); revealed = 0; rt = 0;
			guess = new int[n];
			for (int i = 0; i < n; i++) guess[i] = 1 + rnd.nextInt(1000);
			interval = G.clamp(24.0 / n, 0.03, 1.0);
		}

		private int dist(int i) { return Math.abs(guess[i] - target); }

		@Override protected void step(double dt) {
			rt += dt;
			while (rt >= interval && revealed < n) { rt -= interval; revealed++; }
			if (revealed >= n && rt > 1.5) {
				int best = 0;
				for (int i = 1; i < n; i++) if (dist(i) < dist(best) || (dist(i) == dist(best) && rnd.nextBoolean())) best = i;
				finish(best);
			}
		}

		@Override public String status() { return "Target: " + target; }

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int cx = rx + rw / 2;
			c.textScaled("TARGET: " + target, cx - c.textWidth("TARGET: " + target), ry + 6, 0xFFFFD700, 2f);
			if (revealed > 0) {
				int i = revealed - 1;
				label(c, names[i] + " rolled " + guess[i] + "  (off by " + dist(i) + ")", cx, ry + 34, col(i));
			}
			Integer[] idx = new Integer[Math.min(revealed, n)];
			for (int i = 0; i < idx.length; i++) idx[i] = i;
			java.util.Arrays.sort(idx, (a, b) -> Integer.compare(dist(a), dist(b)));
			for (int k = 0; k < Math.min(5, idx.length); k++) {
				int i = idx[k];
				c.text((k + 1) + ". " + G.cut(c, names[i], rw - 120) + "  " + guess[i] + "  (off " + dist(i) + ")", rx + 12, ry + 56 + k * 12, k == 0 ? 0xFFFFD700 : 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 11
	public static final class HotPotato extends Game {
		private int holder;
		private double passT, roundT, roundLen;
		private double boomX, boomY, boomAt = -9;

		public HotPotato() { super("Hot Potato", "The bomb is passed around. Whoever holds it when the fuse ends is out."); }

		@Override protected boolean square() { return true; }

		private double angle(int i) { return 2 * Math.PI * i / n - Math.PI / 2; }

		@Override protected void init() {
			for (int i = 0; i < n; i++) { x[i] = 0.5 + Math.cos(angle(i)) * 0.4; y[i] = 0.5 + Math.sin(angle(i)) * 0.4; }
			holder = rnd.nextInt(n); passT = 0; roundT = 0;
			roundLen = G.clamp(34.0 / Math.max(1, n - 1), 0.25, 3.0);
		}

		@Override protected void step(double dt) {
			passT += dt; roundT += dt;
			if (roundT >= roundLen) {
				roundT = 0; passT = 0;
				boomX = x[holder]; boomY = y[holder]; boomAt = t;
				int h = holder;
				kill(h, names[h] + " exploded!");
				if (!done) holder = randomAlive();
				return;
			}
			if (passT >= 0.3 && aliveCount > 1) {
				passT = 0;
				int nx = randomAlive();
				if (nx != holder) holder = nx;
			}
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int size = aliveCount > 100 ? 3 : aliveCount > 30 ? 5 : 8;
			for (int i = 0; i < n; i++) {
				if (!alive[i] || i == holder) continue;
				int px = rx + (int) (x[i] * rw), py = ry + (int) (y[i] * rh);
				dot(c, px, py, size, col(i), i);
				if (aliveCount <= 24) label(c, names[i], px, py - 12, 0xFFFFFFFF);
			}
			if (alive[holder]) {
				int px = rx + (int) (x[holder] * rw), py = ry + (int) (y[holder] * rh);
				dot(c, px, py, 12, 0xFFFF6600, holder);
				label(c, "BOMB: " + names[holder], px, py - 16, 0xFFFF6600);
			}
			if (t - boomAt < 0.6) circle(c, rx + (int) (boomX * rw), ry + (int) (boomY * rh), (int) ((t - boomAt) * 90) + 4, 0xFFFFCC00);
			int fw = rw / 2, fx = rx + rw / 4, fy = ry + rh / 2;
			c.fill(fx, fy, fx + fw, fy + 6, 0x66FFFFFF);
			c.fill(fx, fy, fx + (int) (fw * (1 - roundT / roundLen)), fy + 6, 0xFFFF4400);
			label(c, "FUSE", rx + rw / 2, fy - 12, 0xFFAAAAAA);
		}
	}

	// ------------------------------------------------------------------ 12
	public static final class TreasureHunt extends Game {
		private int cols, rows, cells, k, treasureDig, treasureCell = -1, lastDigger = -1;
		private int[] perm, owner;
		private double digAcc, rate;

		public TreasureHunt() { super("Treasure Hunt", "Everyone digs random spots. Find the hidden treasure first."); }

		@Override protected void init() {
			cells = (int) G.clamp(n * 3, 120, 900);
			cols = (int) Math.ceil(Math.sqrt(cells * 1.6)); rows = (int) Math.ceil(cells / (double) cols); cells = cols * rows;
			perm = new int[cells]; owner = new int[cells];
			for (int i = 0; i < cells; i++) { perm[i] = i; owner[i] = -1; }
			for (int i = cells - 1; i > 0; i--) { int j = rnd.nextInt(i + 1); int tmp = perm[i]; perm[i] = perm[j]; perm[j] = tmp; }
			treasureDig = (int) (cells * (0.5 + 0.5 * rnd.nextDouble()));
			treasureDig = Math.min(treasureDig, cells - 1);
			k = 0; digAcc = 0; rate = cells / 34.0;
		}

		@Override protected void step(double dt) {
			digAcc += rate * dt;
			while (digAcc >= 1 && !done && k < cells) {
				digAcc -= 1;
				int cell = perm[k], who = rnd.nextInt(n);
				owner[cell] = who; lastDigger = who;
				if (k == treasureDig) { treasureCell = cell; say(names[who] + " found the treasure!"); finish(who); }
				k++;
			}
			if (!done && k >= cells) finish(lastDigger < 0 ? 0 : lastDigger);
		}

		@Override public String status() { return "Dug " + k + " / " + cells; }

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int top = ry + 14, ah = rh - 16;
			int cw = Math.max(1, rw / cols), ch = Math.max(1, ah / rows);
			int ox = rx + (rw - cw * cols) / 2;
			for (int cell = 0; cell < cells; cell++) {
				int cx = ox + (cell % cols) * cw, cy = top + (cell / cols) * ch;
				int color = owner[cell] < 0 ? 0xFF3A2A1A : G.alpha(col(owner[cell]), 0.8);
				if (cell == treasureCell) color = 0xFFFFD700;
				c.fill(cx, cy, cx + cw - 1, cy + ch - 1, color);
			}
			if (lastDigger >= 0) label(c, names[lastDigger] + " is digging...", rx + rw / 2, ry + 2, col(lastDigger));
		}
	}

	// ------------------------------------------------------------------ 13
	public static final class DiceDuel extends Game {
		private List<Integer> cand;
		private int[] d1, d2;
		private int revealed, round;
		private double rt, interval;

		public DiceDuel() { super("Dice Duel", "Everyone rolls two dice. Highest total wins, ties roll again."); }

		@Override protected void init() {
			cand = new ArrayList<>();
			for (int i = 0; i < n; i++) cand.add(i);
			d1 = new int[n]; d2 = new int[n]; round = 1;
			newRound();
		}

		private void newRound() {
			revealed = 0; rt = 0;
			for (int i : cand) { d1[i] = 1 + rnd.nextInt(6); d2[i] = 1 + rnd.nextInt(6); }
			interval = G.clamp(24.0 / cand.size(), 0.04, 1.0);
		}

		private int total(int i) { return d1[i] + d2[i]; }

		@Override protected void step(double dt) {
			rt += dt;
			while (rt >= interval && revealed < cand.size()) { rt -= interval; revealed++; }
			if (revealed >= cand.size() && rt > 1.4) {
				int max = 0;
				for (int i : cand) max = Math.max(max, total(i));
				List<Integer> tied = new ArrayList<>();
				for (int i : cand) if (total(i) == max) tied.add(i);
				if (tied.size() == 1) { finish(tied.get(0)); return; }
				say("Tie at " + max + " between " + tied.size() + " players - rolling again!");
				cand = tied; round++; newRound();
			}
		}

		@Override public String status() { return "Round " + round; }

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int cx = rx + rw / 2;
			label(c, "ROUND " + round + (round > 1 ? "  (TIE-BREAK)" : "") + "   -   " + cand.size() + " rolling", cx, ry + 6, 0xFFAAAAAA);
			if (revealed > 0) {
				int i = cand.get(revealed - 1);
				int by = ry + 26;
				c.fill(cx - 36, by, cx - 8, by + 28, 0xFFFFFFFF); c.fill(cx + 8, by, cx + 36, by + 28, 0xFFFFFFFF);
				c.textScaled("" + d1[i], cx - 26, by + 5, 0xFF000000, 2f);
				c.textScaled("" + d2[i], cx + 18, by + 5, 0xFF000000, 2f);
				label(c, names[i] + " rolled " + total(i), cx, by + 34, col(i));
			}
			Integer[] idx = new Integer[revealed];
			for (int k = 0; k < revealed; k++) idx[k] = cand.get(k);
			java.util.Arrays.sort(idx, (a, b) -> Integer.compare(total(b), total(a)));
			for (int k = 0; k < Math.min(5, idx.length); k++) {
				int i = idx[k];
				c.text((k + 1) + ". " + G.cut(c, names[i], rw - 80) + "  " + total(i), rx + 12, ry + 100 + k * 12, k == 0 ? 0xFFFFD700 : 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 14
	public static final class LaserSweep extends Game {
		private double theta;
		private double[] ang, rad;

		public LaserSweep() { super("Laser Sweep", "A laser spins faster and faster. Dodge it or get zapped."); }

		@Override protected boolean square() { return true; }

		private double width() { return Math.min(1.2, 0.35 + 1.5 / Math.max(1, aliveCount)); }

		@Override protected void init() {
			ang = new double[n]; rad = new double[n];
			theta = rnd.nextDouble() * 6.283;
			for (int i = 0; i < n; i++) { ang[i] = rnd.nextDouble() * 6.283; rad[i] = 0.06 + 0.36 * Math.sqrt(rnd.nextDouble()); }
		}

		private static double wrap(double a) {
			a %= 2 * Math.PI;
			return a < 0 ? a + 2 * Math.PI : a;
		}

		@Override protected void step(double dt) {
			double omega = 1.6 + 0.04 * t;
			theta = wrap(theta + omega * dt);
			double w = width();
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				double diff = wrap(theta - ang[i]);
				if (diff <= w) {
					if (rnd.nextDouble() < Math.max(0.3, 0.72 - 0.006 * t)) {
						ang[i] = wrap(theta - w - 0.15 - rnd.nextDouble() * 0.5);
					} else {
						kill(i, names[i] + " was zapped");
					}
				}
			}
			if (!done && t > 75) forceFinish();
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			int cx = rx + rw / 2, cy = ry + rh / 2, R = (int) (rw * 0.46);
			// Futuristic laser arena: layered rings, illuminated hub and a multi-pass neon beam.
			int pulse = (int) (Math.sin(t * 4.2) * 2);
			circle(c, cx, cy, R, 0xFF526477);
			circle(c, cx, cy, R - 5, 0x555B83A8);
			circle(c, cx, cy, Math.max(8, R / 3), 0x334B83A8);
			circle(c, cx, cy, 7 + pulse, 0xFFFF6688);
			circle(c, cx, cy, 3 + pulse / 2, 0xFFFFE6EE);
			double w = width();
			for (int k = 8; k >= 0; k--) {
				double a = theta - w * k / 8.0;
				int ex = cx + (int) (Math.cos(a) * R), ey = cy + (int) (Math.sin(a) * R);
				int glow = k == 0 ? 0x99FF174F : 0x33FF315F;
				line(c, cx, cy, ex, ey, glow);
			}
			int lx = cx + (int) (Math.cos(theta) * R), ly = cy + (int) (Math.sin(theta) * R);
			line(c, cx, cy, lx, ly, 0xFFFF315F);
			line(c, cx, cy, lx, ly, 0xFFFFE4EA);
			int size = aliveCount > 150 ? 3 : aliveCount > 40 ? 5 : 7;
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				int px = cx + (int) (Math.cos(ang[i]) * rad[i] * rw), py = cy + (int) (Math.sin(ang[i]) * rad[i] * rh);
				dot(c, px, py, size, col(i), i);
				if (aliveCount <= 20) label(c, names[i], px, py - 11, 0xFFFFFFFF);
			}
		}
	}

	// ------------------------------------------------------------------ 15
	public static final class RedLightGreenLight extends Game {
		private double[] p, sp, steady;
		private boolean green;
		private double switchAt;

		public RedLightGreenLight() { super("Red Light, Green Light", "Run on green, freeze on red. Move on red and you are out."); }

		@Override protected void init() {
			p = new double[n]; sp = new double[n]; steady = new double[n];
			for (int i = 0; i < n; i++) { y[i] = 0.12 + 0.82 * (i + 0.5) / n; sp[i] = (1 / 30.0) * (0.6 + rnd.nextDouble() * 0.9); steady[i] = rnd.nextDouble(); }
			green = true; switchAt = 2.5;
		}

		@Override protected void step(double dt) {
			if (t >= switchAt) {
				green = !green;
				switchAt = t + (green ? 1.5 + rnd.nextDouble() * 2.0 : 1.5 + rnd.nextDouble() * 1.5);
			}
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				if (green) {
					p[i] += sp[i] * dt * 1.6 * (0.7 + 0.6 * rnd.nextDouble());
					if (p[i] >= 1) { finish(i); return; }
				} else if (rnd.nextDouble() < (1 - steady[i]) * 2.2 * dt) {
					kill(i, names[i] + " moved on red");
				}
			}
		}

		@Override protected void draw(Canvas c, int rx, int ry, int rw, int rh) {
			c.fill(rx + rw / 2 - 40, ry + 2, rx + rw / 2 + 40, ry + 14, green ? 0xFF22AA22 : 0xFFCC2222);
			label(c, green ? "GREEN LIGHT" : "RED LIGHT", rx + rw / 2, ry + 4, 0xFFFFFFFF);
			int left = rx + 10, right = rx + rw - 14, top = ry + 18, ah = rh - 20;
			for (int k = 0; k < ah; k += 8) c.fill(right, top + k, right + 4, top + 4 + k, (k / 8) % 2 == 0 ? 0xFFFFFFFF : 0xFF222222);
			int size = aliveCount > 150 ? 2 : aliveCount > 60 ? 3 : aliveCount > 25 ? 4 : 6;
			int lead = -1;
			for (int i = 0; i < n; i++) {
				if (!alive[i]) continue;
				if (lead < 0 || p[i] > p[lead]) lead = i;
				dot(c, left + (int) (p[i] * (right - left)), top + (int) (y[i] * ah), size, col(i), i);
			}
			if (lead >= 0) {
				int px = left + (int) (p[lead] * (right - left)), py = top + (int) (y[lead] * ah);
				String s = names[lead];
				c.text(s, Math.min(px + 6, rx + rw - c.textWidth(s) - 4), Math.max(top, py - 4), 0xFFFFD700);
			}
		}
	}
}
