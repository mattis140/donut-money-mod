package de.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Normal Minecraft sounds, each can be switched off. */
public final class Sounds {
	public static void payment() {
		if (DonutProfitClient.config.soundPayment) play(SoundEvents.EXPERIENCE_ORB_PICKUP);
	}

	public static void newBid() {
		if (DonutProfitClient.config.soundBid) play(SoundEvents.NOTE_BLOCK_PLING.value());
	}

	public static void auctionEnd() {
		if (DonutProfitClient.config.soundAuction) play(SoundEvents.PLAYER_LEVELUP);
	}

	public static void timerEnd() {
		if (DonutProfitClient.config.soundTimer) play(SoundEvents.NOTE_BLOCK_BELL.value());
	}

	private static void play(SoundEvent sound) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F));
	}
}
