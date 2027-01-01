package de.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** "Farm - time is up!" above the middle of the screen. */
public final class TimerMessage {
	private static final long DURATION = 5000;
	private static String text;
	private static long until;

	public static void show(String name) {
		text = name + " - time is up!";
		until = 0; // the time starts when it is visible for the first time
	}

	public static void draw(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (text == null || client.gui.screen() != null || client.gui.hud.isHidden()) return;
		long now = System.currentTimeMillis();
		if (until == 0) until = now + DURATION;
		if (now > until) {
			text = null;
			return;
		}
		int center = graphics.guiWidth() / 2;
		int top = graphics.guiHeight() / 2 - 70;
		int width = client.font.width(text) + 24;
		graphics.fill(center - width / 2, top, center + width / 2, top + 24, 0xC0000000);
		graphics.fill(center - width / 2, top, center + width / 2, top + 2, Theme.current().accent());
		graphics.centeredText(client.font, text, center, top + 9, 0xFFFFFFFF);
	}
}
