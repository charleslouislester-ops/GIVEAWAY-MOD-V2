package com.twitchgiveaway.core;

import com.twitchgiveaway.games.Games;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** One giveaway at a time: waiting list, the game, then the winner screen. */
public final class Session {
	public enum Phase { IDLE, JOINING, PLAYING, WINNER }

	public static final Session I = new Session();
	public static final long WINNER_SHOW_MS = 25_000;
	public static final long POPUP_MS = 6_500;

	public Phase phase = Phase.IDLE;
	public int gameIndex;
	public String prize = "";
	public String notice = "";
	public long joinEndMs;
	public long joinStartMs;
	public long winnerStartMs;
	public long endFlashUntilMs;
	public Game game;
	public String winnerName, winnerLogin;
	public String popupName;
	public int duplicatesBlocked;
	public int totalWinners;
	public String lastWinnerName = "None yet";
	public long popupUntil;
	public Consumer<String> localMessage = s -> {};

	private final LinkedHashMap<String, String> byLogin = new LinkedHashMap<>(); // login -> shown name
	private final Map<String, String> loginOfName = new HashMap<>();
	private final Set<String> usedNames = new HashSet<>();
	private long winnerUntil;
	private int testCounter;

	private Session() {}

	public int joined() { return byLogin.size(); }

	public List<String> entrants() { return new ArrayList<>(byLogin.values()); }

	public double joinProgress() {
		if (joinStartMs <= 0 || joinEndMs <= joinStartMs) return 0;
		return G.clamp((double) (System.currentTimeMillis() - joinStartMs) / (joinEndMs - joinStartMs), 0, 1);
	}

	public String gameName() { return Games.nameOf(gameIndex); }

	public long msLeft() { return Math.max(0, joinEndMs - System.currentTimeMillis()); }

	public boolean start(int gameIdx, String prizeText, double minutes) {
		if (phase != Phase.IDLE) { notice = "A giveaway is already running"; return false; }
		byLogin.clear(); loginOfName.clear(); usedNames.clear(); testCounter = 0; duplicatesBlocked = 0;
		gameIndex = gameIdx;
		prize = prizeText == null ? "" : prizeText.trim();
		joinStartMs = System.currentTimeMillis();
		joinEndMs = joinStartMs + (long) (Math.max(0.05, Math.min(120, minutes)) * 60_000);
		popupName = null; winnerName = null; winnerLogin = null; winnerStartMs = 0; game = null;
		phase = Phase.JOINING;
		notice = "";
		return true;
	}

	public void startGameNow() {
		if (phase != Phase.JOINING) return;
		if (byLogin.isEmpty()) {
			notice = "Nobody joined, giveaway cancelled";
			localMessage.accept("Giveaway cancelled: nobody joined.");
			phase = Phase.IDLE;
			return;
		}
		endFlashUntilMs = System.currentTimeMillis() + 1_000;
		game = Games.create(gameIndex);
		game.start(new ArrayList<>(byLogin.values()));
		phase = Phase.PLAYING;
		GameAudio.gameStart();
	}

	public void cancel() {
		phase = Phase.IDLE;
		game = null;
		notice = "Giveaway cancelled";
	}

	public void tick(double dt) {
		GameAudio.tick();
		TwitchChat.Msg m;
		while ((m = TwitchChat.INBOX.poll()) != null) handleChat(m.login(), m.display(), m.text());
		long now = System.currentTimeMillis();
		switch (phase) {
			case JOINING -> { if (now >= joinEndMs) startGameNow(); }
			case PLAYING -> {
				game.update(dt);
				if (game.isDone()) {
					winnerName = game.winner();
					lastWinnerName = winnerName;
					totalWinners++;
					winnerStartMs = now;
					winnerLogin = loginOfName.getOrDefault(winnerName, "");
					winnerUntil = now + WINNER_SHOW_MS;
					phase = Phase.WINNER;
					String who = winnerLogin.isEmpty() || winnerLogin.equalsIgnoreCase(winnerName) ? winnerName : winnerName + " (twitch: " + winnerLogin + ")";
					localMessage.accept("Giveaway winner: " + who + (prize.isEmpty() ? "" : "  -  prize: " + prize));
				}
			}
			case WINNER -> { if (now >= winnerUntil) { phase = Phase.IDLE; game = null; } }
			default -> {}
		}
	}

	/** Handles one Twitch chat line. Only "!join" (optionally followed by a name) does anything. */
	public void handleChat(String login, String display, String text) {
		if (phase != Phase.JOINING || System.currentTimeMillis() >= joinEndMs || text == null) return;
		String[] parts = text.trim().split("\\s+");
		if (parts.length == 0 || !parts[0].equalsIgnoreCase("!join")) return;
		if (byLogin.containsKey(login)) { duplicatesBlocked++; return; }
		// The giveaway list displays the Minecraft IGN supplied after !join.
		if (parts.length < 2) {
			localMessage.accept("To enter, type !join YourMinecraftIGN in Twitch chat.");
			return;
		}
		String minecraftIgn = sanitize(parts[1]);
		if (minecraftIgn.isEmpty()) {
			localMessage.accept("Please include your Minecraft IGN: !join YourMinecraftIGN");
			return;
		}
		addEntry(login, minecraftIgn);
	}

	private void addEntry(String login, String wanted) {
		String shown = wanted;
		int k = 2;
		while (usedNames.contains(shown.toLowerCase())) shown = wanted + "_" + k++;
		usedNames.add(shown.toLowerCase());
		byLogin.put(login, shown);
		loginOfName.put(shown, login);
		popupName = shown;
		popupUntil = System.currentTimeMillis() + POPUP_MS;
	}

	public void addTestViewers(int count) {
		if (phase != Phase.JOINING) return;
		String[] pool = {"Steve", "Alex", "Creeper", "Enderman", "Notch", "Herobrine", "Zombie", "Skeleton", "Piglin", "Villager", "Axolotl", "Panda", "Fox", "Wolf", "Parrot"};
		for (int i = 0; i < count; i++) {
			testCounter++;
			String base = pool[(testCounter - 1) % pool.length];
			addEntry("test_" + testCounter, testCounter <= pool.length ? base : base + testCounter);
		}
	}

	private static String sanitize(String s) {
		StringBuilder b = new StringBuilder();
		for (char ch : s.toCharArray()) if (Character.isLetterOrDigit(ch) || ch == '_') b.append(ch);
		return b.length() > 16 ? b.substring(0, 16) : b.toString();
	}
}
