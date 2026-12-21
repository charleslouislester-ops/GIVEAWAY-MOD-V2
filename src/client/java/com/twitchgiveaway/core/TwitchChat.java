package com.twitchgiveaway.core;

import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/**
 * Read-only Twitch chat connection. It logs in anonymously (justinfan nick), so no token or
 * password is ever needed or stored, and it can never send messages to your chat.
 */
public final class TwitchChat {
	public record Msg(String login, String display, String text) {}

	public static final ConcurrentLinkedQueue<Msg> INBOX = new ConcurrentLinkedQueue<>();

	private static volatile boolean running;
	private static volatile Socket socket;
	private static volatile String status = "Not connected";
	private static volatile String channel = "";
	private static Thread thread;

	private TwitchChat() {}

	public static String status() { return status; }

	public static boolean isRunning() { return running; }

	public static String channel() { return channel; }

	public static String cleanChannel(String raw) {
		if (raw == null) return "";
		String s = raw.trim().toLowerCase();
		int slash = s.lastIndexOf('/');
		if (slash >= 0) s = s.substring(slash + 1);
		if (s.startsWith("#")) s = s.substring(1);
		return s.matches("[a-z0-9_]{3,25}") ? s : "";
	}

	public static synchronized void connect(String rawChannel) {
		disconnect();
		String ch = cleanChannel(rawChannel);
		if (ch.isEmpty()) { status = "Enter your Twitch channel name first"; return; }
		channel = ch;
		running = true;
		status = "Connecting to #" + ch + "...";
		thread = new Thread(() -> loop(ch), "TwitchGiveaway-Chat");
		thread.setDaemon(true);
		thread.start();
	}

	public static synchronized void disconnect() {
		running = false;
		closeQuietly();
		if (thread != null) thread.interrupt();
		thread = null;
		status = "Not connected";
		INBOX.clear();
	}

	private static void closeQuietly() {
		Socket s = socket;
		socket = null;
		if (s != null) try { s.close(); } catch (IOException ignored) {}
	}

	private static void loop(String ch) {
		Random rnd = new Random();
		while (running && ch.equals(channel)) {
			try {
				Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697);
				socket = s;
				s.setSoTimeout(6 * 60 * 1000);
				Writer out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
				BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
				send(out, "CAP REQ :twitch.tv/tags");
				send(out, "PASS SCHMOOPIIE");
				send(out, "NICK justinfan" + (10000 + rnd.nextInt(80000)));
				send(out, "JOIN #" + ch);
				String line;
				while (running && (line = in.readLine()) != null) {
					if (line.startsWith("PING")) { send(out, "PONG :tmi.twitch.tv"); continue; }
					parseLine(line, m -> INBOX.add(m));
					if (line.contains(" 366 ") || line.contains(" JOIN #")) status = "Connected to #" + ch;
					else if (line.contains(" NOTICE ")) status = "Twitch: " + line.substring(line.indexOf(" :") + 2);
				}
				if (running) status = "Disconnected, retrying...";
			} catch (Exception e) {
				if (running) status = "Connection problem, retrying...";
			} finally {
				closeQuietly();
			}
			if (!running) break;
			try { Thread.sleep(5000); } catch (InterruptedException e) { break; }
		}
	}

	private static void send(Writer w, String line) throws IOException {
		w.write(line + "\r\n");
		w.flush();
	}

	/** Parses one raw IRC line; calls sink for chat messages. Public for testing. */
	public static void parseLine(String line, Consumer<Msg> sink) {
		String rest = line, tags = "";
		if (rest.startsWith("@")) {
			int sp = rest.indexOf(' ');
			if (sp < 0) return;
			tags = rest.substring(1, sp);
			rest = rest.substring(sp + 1);
		}
		if (!rest.startsWith(":")) return;
		int sp1 = rest.indexOf(' ');
		if (sp1 < 0) return;
		String prefix = rest.substring(1, sp1), r2 = rest.substring(sp1 + 1);
		if (!r2.startsWith("PRIVMSG ")) return;
		int c = r2.indexOf(" :");
		if (c < 0) return;
		String text = r2.substring(c + 2);
		int bang = prefix.indexOf('!');
		String login = bang > 0 ? prefix.substring(0, bang) : prefix;
		String display = tag(tags, "display-name");
		if (display.isEmpty()) display = login;
		sink.accept(new Msg(login.toLowerCase(), display, text));
	}

	private static String tag(String tags, String key) {
		for (String part : tags.split(";")) {
			int eq = part.indexOf('=');
			if (eq > 0 && part.substring(0, eq).equals(key)) return part.substring(eq + 1).replace("\\s", " ");
		}
		return "";
	}
}
