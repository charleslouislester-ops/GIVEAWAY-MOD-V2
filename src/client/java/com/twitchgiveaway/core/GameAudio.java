package com.twitchgiveaway.core;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;

/** Short in-game audio cues for the giveaway show. */
public final class GameAudio {
	private GameAudio() {}

	private static void play(float volume, float pitch) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), volume, pitch);
	}

	public static void gameStart() {
		play(0.9f, 0.72f);
		play(0.8f, 1.18f);
		play(0.8f, 1.48f);
	}

	public static void elimination() {
		play(0.5f, 0.62f + (float) Math.random() * 0.3f);
	}

	public static void winner() {
		play(1.0f, 0.82f);
		play(1.0f, 1.12f);
		play(0.9f, 1.42f);
	}
}
