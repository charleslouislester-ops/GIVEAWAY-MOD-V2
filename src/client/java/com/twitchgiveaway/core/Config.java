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
	public static int game = 0;
	public static double hudScale = 1.0;
	public static double arenaScale = 1.0;
	public static double dashboardScale = 1.0;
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
			try { game = Integer.parseInt(p.getProperty("game", "0")); } catch (NumberFormatException ignored) {}
		try { hudScale = Math.max(0.35, Math.min(2.0, Double.parseDouble(p.getProperty("hudScale", "1.0")))); } catch (NumberFormatException ignored) {}
		try { arenaScale = Math.max(0.5, Math.min(1.5, Double.parseDouble(p.getProperty("arenaScale", "1.0")))); } catch (NumberFormatException ignored) {}
		try { dashboardScale = Math.max(0.7, Math.min(1.3, Double.parseDouble(p.getProperty("dashboardScale", "1.0")))); } catch (NumberFormatException ignored) {}
		try { hudX = Integer.parseInt(p.getProperty("hudX", "-1")); hudY = Integer.parseInt(p.getProperty("hudY", "8")); dashboardX = Integer.parseInt(p.getProperty("dashboardX", "0")); dashboardY = Integer.parseInt(p.getProperty("dashboardY", "0")); arenaX = Integer.parseInt(p.getProperty("arenaX", "-1")); arenaY = Integer.parseInt(p.getProperty("arenaY", "-1")); hudMoveMode = Boolean.parseBoolean(p.getProperty("hudMoveMode", "false")); } catch (NumberFormatException ignored) {}
		} catch (IOException ignored) {}
	}

	public static void save() {
		if (file == null) return;
		Properties p = new Properties();
		p.setProperty("channel", channel);
		p.setProperty("minutes", minutes);
		p.setProperty("prize", prize);
		p.setProperty("game", Integer.toString(game));
		p.setProperty("hudScale", Double.toString(hudScale));
		p.setProperty("arenaScale", Double.toString(arenaScale));
		p.setProperty("dashboardScale", Double.toString(dashboardScale));
		p.setProperty("hudX", Integer.toString(hudX)); p.setProperty("hudY", Integer.toString(hudY));
		p.setProperty("dashboardX", Integer.toString(dashboardX)); p.setProperty("dashboardY", Integer.toString(dashboardY)); p.setProperty("arenaX", Integer.toString(arenaX)); p.setProperty("arenaY", Integer.toString(arenaY)); p.setProperty("hudMoveMode", Boolean.toString(hudMoveMode));
		try (OutputStream out = Files.newOutputStream(file)) {
			p.store(out, "Twitch Giveaway settings");
		} catch (IOException ignored) {}
	}

	public static double minutesValue() {
		try { return Double.parseDouble(minutes.trim().replace(',', '.')); } catch (NumberFormatException e) { return 5; }
	}
}
