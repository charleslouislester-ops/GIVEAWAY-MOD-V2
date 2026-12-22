package com.twitchgiveaway.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * Layered sound cues for the giveaway show.
 * Uses a small delayed queue, following the approach used by PayAlert,
 * so each moment can have its own sequence rather than one repeated click.
 */
public final class GameAudio {
	private GameAudio() {}

	private record Cue(long atMs, Object sound, float pitch, float volume) {}
	private static final List<Cue> PENDING = new ArrayList<>();

	private static void add(long delayMs, Object sound, float pitch, float volume) {
		PENDING.add(new Cue(System.currentTimeMillis() + delayMs, sound, pitch, volume));
	}

	private static void play(Object sound, float pitch, float volume) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || volume <= 0.001f) return;
		SoundEvent event = null;
		if (sound instanceof SoundEvent se) event = se;
		else if (sound instanceof Holder<?> holder && holder.value() instanceof SoundEvent se) event = se;
		if (event != null) mc.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
	}

	/** Called every client tick to play cues when their scheduled time arrives. */
	public static void tick() {
		if (PENDING.isEmpty()) return;
		long now = System.currentTimeMillis();
		PENDING.removeIf(cue -> {
			if (now < cue.atMs()) return false;
			play(cue.sound(), cue.pitch(), cue.volume());
			return true;
		});
	}

	public static void stopAll() {
		PENDING.clear();
	}

	/** Rising sci-fi charge-up, then a bright launch cue. */
	public static void gameStart() {
		PENDING.clear();
		add(0, SoundEvents.BEACON_ACTIVATE, 0.72f, 0.75f);
		add(180, SoundEvents.AMETHYST_BLOCK_CHIME, 0.78f, 0.85f);
		add(330, SoundEvents.AMETHYST_BLOCK_CHIME, 1.08f, 0.9f);
		add(490, SoundEvents.AMETHYST_BLOCK_CHIME, 1.42f, 0.95f);
		add(720, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.9f, 0.7f);
	}

	/** Short zap/pop for an elimination, with a little pitch variation. */
	public static void elimination() {
		float pitch = 0.78f + (float) Math.random() * 0.32f;
		add(0, SoundEvents.AMETHYST_BLOCK_CHIME, pitch, 0.48f);
		add(85, SoundEvents.AMETHYST_BLOCK_CHIME, pitch * 1.32f, 0.34f);
	}

	/** Big layered winner sting: totem pop, impact, sparkle and victory chime. */
	public static void winner() {
		add(0, SoundEvents.TOTEM_USE, 0.82f, 0.95f);
		add(320, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 0.85f);
		add(760, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.92f, 0.9f);
		add(1_050, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 0.9f);
		add(1_260, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.9f);
		add(1_480, SoundEvents.AMETHYST_BLOCK_CHIME, 1.52f, 0.95f);
		add(1_900, SoundEvents.PLAYER_LEVELUP, 1.0f, 0.9f);
		add(2_500, SoundEvents.FIREWORK_ROCKET_BLAST, 1.08f, 0.8f);
		add(3_000, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.15f, 0.75f);
	}
}
