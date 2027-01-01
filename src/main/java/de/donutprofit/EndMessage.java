package de.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** The big "auction ended" box in the middle of the screen. */
public final class EndMessage {
	private static final long DURATION = 8000;
	private static AuctionLog.Result result;
	private static long until;

	public static void show(AuctionLog.Result ended) {
		result = ended;
		until = 0; // the time starts when it is visible for the first time
	}

	/** True from the end of an auction until the message has disappeared. */
	public static boolean active() {
		return result != null;
	}

	public static void draw(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (result == null || client.gui.screen() != null || client.gui.hud.isHidden()) return;
		long now = System.currentTimeMillis();
		if (until == 0) until = now + DURATION;
		if (now > until) {
			result = null;
			return;
		}

		String winner = result.winner().isEmpty() ? "No winner" : "Winner: " + result.winner();
		String prize = result.winner().isEmpty() ? result.item()
				: result.item() + " for " + Auction.money(result.winnerBid());
		ItemStack icon = ItemIcons.stack(result.itemId());

		int center = graphics.guiWidth() / 2;
		int top = graphics.guiHeight() / 2 - 40;
		int width = Math.max(Math.max(client.font.width("AUCTION ENDED") * 2, client.font.width(winner)),
				client.font.width(prize) + 20) + 24;
		graphics.fill(center - width / 2, top, center + width / 2, top + 66, 0xC0000000);
		graphics.fill(center - width / 2, top, center + width / 2, top + 2, Theme.current().accent());

		graphics.pose().pushMatrix();
		graphics.pose().translate(center, top + 8);
		graphics.pose().scale(2.0F, 2.0F);
		graphics.centeredText(client.font, "AUCTION ENDED", 0, 0, Theme.current().accent());
		graphics.pose().popMatrix();

		graphics.centeredText(client.font, winner, center, top + 32, 0xFFFFFFFF);
		int prizeLeft = center - (client.font.width(prize) + 20) / 2;
		graphics.item(icon, prizeLeft, top + 44);
		graphics.text(client.font, prize, prizeLeft + 20, top + 48, 0xFF55FF55, true);
	}
}
