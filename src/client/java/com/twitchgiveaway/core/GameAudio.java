package com.twitchgiveaway.core;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Short in-game audio cues for the giveaway show. */
public final class GameAudio {
	private GameAudio() {}

	private static void play(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.playSound(sound, SoundSource.MASTER, volume, pitch);
	}

	public static void gameStart() {
		play(SoundEvents.UI_BUTTON_CLICK, 0.9f, 0.75f);
		play(SoundEvents.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.35f);
	}

	public static void elimination() {
		play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.45f, 0.65f + (float) Math.random() * 0.35f);
	}

	public static void winner() {
		play(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 0.8f);
		play(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 0.9f, 1.0f);
	}
}
