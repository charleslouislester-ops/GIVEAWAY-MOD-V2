package com.twitchgiveaway.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Remembers the last settings in config/twitchgiveaway.properties. */
public final class Config {
	public static String channel = "";
	public static String minutes = "5";
	public static String prize = "";
	public static String giveawayTitle = "TECHOISNTDEAD'S GIVEAWAYS";
	public static int game = 0;
	public static double hudScale = 1.0;
	public static double arenaScale = 1.0;
	public static double dashboardScale = 1.0;
	// Dashboard appearance (STYLE tab).
	public static int dashBackground = 0xF20D0A18;
	public static int dashPanel = 0xCC080611;
	public static int dashAccent = 0xFFB46BFF;
	public static int dashText = 0xFFE8D9FF;
	public static int dashMuted = 0xFFBEB4CE;
	// In-game HUD and arena appearance (LOOK tab).
	public static int lookBackground = 0xF20D0A18;
	public static int lookPanel = 0x553F2670;
	public static int lookAccent = 0xFFB46BFF;
	public static int lookText = 0xFFE8D9FF;
	public static int themePreset = 0;
	public static int lookPreset = 0;
	public static int hudX = -1, hudY = 8;
	public static int dashboardX = 0, dashboardY = 0;
	public static int arenaX = -1, arenaY = -1;
	public static boolean hudMoveMode = false;
	private static Path file;

	private Config() {}

	public static void load(Path path) {
		file = path;
		if (!Files.exists(path)) return;
		try (InputStream in = Files.newInputStream(path)) {
			Properties p = new Properties();
			p.load(in);
			channel = p.getProperty("channel", channel);
			minutes = p.getProperty("minutes", minutes);
			prize = p.getProperty("prize", prize);
			giveawayTitle = p.getProperty("giveawayTitle", giveawayTitle);
			try { game = Integer.parseInt(p.getProperty("game", "0")); } catch (NumberFormatException ignored) {}
		try { hudScale = Math.max(0.35, Math.min(2.0, Double.parseDouble(p.getProperty("hudScale", "1.0")))); } catch (NumberFormatException ignored) {}
		try { arenaScale = Math.max(0.5, Math.min(1.5, Double.parseDouble(p.getProperty("arenaScale", "1.0")))); } catch (NumberFormatException ignored) {}
		try { dashboardScale = Math.max(0.7, Math.min(1.3, Double.parseDouble(p.getProperty("dashboardScale", "1.0")))); } catch (NumberFormatException ignored) {}
		dashBackground = color(p, "dashBackground", dashBackground);
		dashPanel = color(p, "dashPanel", dashPanel);
		dashAccent = color(p, "dashAccent", dashAccent);
		dashText = color(p, "dashText", dashText);
		dashMuted = color(p, "dashMuted", dashMuted);
		lookBackground = color(p, "lookBackground", lookBackground);
		lookPanel = color(p, "lookPanel", lookPanel);
		lookAccent = color(p, "lookAccent", lookAccent);
		lookText = color(p, "lookText", lookText);
		try { themePreset = Integer.parseInt(p.getProperty("themePreset", "0")); } catch (NumberFormatException ignored) {}
		try { lookPreset = Integer.parseInt(p.getProperty("lookPreset", "0")); } catch (NumberFormatException ignored) {}
		try { hudX = Integer.parseInt(p.getProperty("hudX", "-1")); hudY = Integer.parseInt(p.getProperty("hudY", "8")); dashboardX = Integer.parseInt(p.getProperty("dashboardX", "0")); dashboardY = Integer.parseInt(p.getProperty("dashboardY", "0")); arenaX = Integer.parseInt(p.getProperty("arenaX", "-1")); arenaY = Integer.parseInt(p.getProperty("arenaY", "-1")); hudMoveMode = Boolean.parseBoolean(p.getProperty("hudMoveMode", "false")); } catch (NumberFormatException ignored) {}
		} catch (IOException ignored) {}
	}

	public static void save() {
		if (file == null) return;
		Properties p = new Properties();
		p.setProperty("channel", channel);
		p.setProperty("minutes", minutes);
		p.setProperty("prize", prize);
		p.setProperty("giveawayTitle", giveawayTitle);
		p.setProperty("game", Integer.toString(game));
		p.setProperty("hudScale", Double.toString(hudScale));
		p.setProperty("arenaScale", Double.toString(arenaScale));
		p.setProperty("dashboardScale", Double.toString(dashboardScale));
		p.setProperty("dashBackground", hex(dashBackground)); p.setProperty("dashPanel", hex(dashPanel));
		p.setProperty("dashAccent", hex(dashAccent)); p.setProperty("dashText", hex(dashText)); p.setProperty("dashMuted", hex(dashMuted));
		p.setProperty("lookBackground", hex(lookBackground)); p.setProperty("lookPanel", hex(lookPanel));
		p.setProperty("lookAccent", hex(lookAccent)); p.setProperty("lookText", hex(lookText));
		p.setProperty("themePreset", Integer.toString(themePreset)); p.setProperty("lookPreset", Integer.toString(lookPreset));
		p.setProperty("hudX", Integer.toString(hudX)); p.setProperty("hudY", Integer.toString(hudY));
		p.setProperty("dashboardX", Integer.toString(dashboardX)); p.setProperty("dashboardY", Integer.toString(dashboardY)); p.setProperty("arenaX", Integer.toString(arenaX)); p.setProperty("arenaY", Integer.toString(arenaY)); p.setProperty("hudMoveMode", Boolean.toString(hudMoveMode));
		try (OutputStream out = Files.newOutputStream(file)) {
			p.store(out, "Twitch Giveaway settings");
		} catch (IOException ignored) {}
	}

	private static int color(Properties p, String key, int fallback) {
		try { return (int) Long.parseLong(p.getProperty(key, hex(fallback)).replace("#", "").replace("0x", ""), 16); }
		catch (NumberFormatException ignored) { return fallback; }
	}
	public static String hex(int color) { return String.format("%08X", color); }
	public static int parseColor(String value, int fallback) {
		if (value == null) return fallback;
		String s = value.trim().replace("#", "").replace("0x", "").replace("0X", "");
		try {
			long parsed = Long.parseLong(s, 16);
			if (s.length() <= 6) parsed |= 0xFF000000L;
			return (int) parsed;
		} catch (NumberFormatException ignored) { return fallback; }
	}
	public static void applyDashboardPreset(int preset) {
		themePreset = Math.floorMod(preset, 3);
		switch (themePreset) {
			case 1 -> { dashBackground=0xF20B111B; dashPanel=0xCC050A12; dashAccent=0xFF62C9FF; dashText=0xFFE4F5FF; dashMuted=0xFF9BB5C8; }
			case 2 -> { dashBackground=0xF2180D0D; dashPanel=0xCC100707; dashAccent=0xFFFF6688; dashText=0xFFFFE8EE; dashMuted=0xFFD0AAB4; }
			default -> { dashBackground=0xF20D0A18; dashPanel=0xCC080611; dashAccent=0xFFB46BFF; dashText=0xFFE8D9FF; dashMuted=0xFFBEB4CE; }
		}
		save();
	}
	public static void applyLookPreset(int preset) {
		lookPreset = Math.floorMod(preset, 3);
		switch (lookPreset) {
			case 1 -> { lookBackground=0xF20B111B; lookPanel=0x55335C78; lookAccent=0xFF62C9FF; lookText=0xFFE4F5FF; }
			case 2 -> { lookBackground=0xF2180D0D; lookPanel=0x556A293A; lookAccent=0xFFFF6688; lookText=0xFFFFE8EE; }
			default -> { lookBackground=0xF20D0A18; lookPanel=0x553F2670; lookAccent=0xFFB46BFF; lookText=0xFFE8D9FF; }
		}
		save();
	}
	public static double minutesValue() {
		try { return Double.parseDouble(minutes.trim().replace(',', '.')); } catch (NumberFormatException e) { return 5; }
	}
}
