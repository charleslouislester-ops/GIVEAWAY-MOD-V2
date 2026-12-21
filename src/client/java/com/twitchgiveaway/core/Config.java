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
		try (OutputStream out = Files.newOutputStream(file)) {
			p.store(out, "Twitch Giveaway settings");
		} catch (IOException ignored) {}
	}

	public static double minutesValue() {
		try { return Double.parseDouble(minutes.trim().replace(',', '.')); } catch (NumberFormatException e) { return 5; }
	}
}
