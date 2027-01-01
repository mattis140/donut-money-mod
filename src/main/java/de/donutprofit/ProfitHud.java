package de.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class ProfitHud {
	private static final String TITLE = "PROFIT OF THE DAY";
	private static final int PROFIT_HEIGHT = 34;
	private static final int STREAK_HEIGHT = 16;

	private static final int AUCTION_HEIGHT = 38;

	private static boolean auctionShown() {
		Auction auction = DonutProfitClient.auction;
		if (!DonutProfitClient.config.showAuction || auction == null) return false;
		// after the end it stays only as long as the message in the middle
		return auction.running(System.currentTimeMillis()) || EndMessage.active();
	}

	private static String[] auctionLines() {
		Auction auction = DonutProfitClient.auction;
		long now = System.currentTimeMillis();
		Auction.Bid leader = auction.leader();
		return new String[]{
				"AUCTION: " + auction.label(),
				auction.running(now) ? "Time left: " + auction.timeLeft(now) : "Ended",
				leader == null ? "Start bid: " + Auction.money(auction.startBid)
						: "Highest bidder: " + leader.player() + " (" + Auction.money(leader.total()) + ")"
		};
	}

	private static final int TIMER_HEIGHT = 16;

	private static boolean timerShown() {
		return DonutProfitClient.config.showTimer && DonutProfitClient.timer != null;
	}

	public static int height() {
		Config config = DonutProfitClient.config;
		int height = config.showProfit ? PROFIT_HEIGHT : 0;
		if (config.showStreak) height += (height > 0 ? 2 : 0) + STREAK_HEIGHT;
		if (timerShown()) height += (height > 0 ? 2 : 0) + TIMER_HEIGHT;
		if (auctionShown()) height += (height > 0 ? 2 : 0) + AUCTION_HEIGHT;
		return height;
	}

	public static int width() {
		Minecraft client = Minecraft.getInstance();
		Config config = DonutProfitClient.config;
		int width = 0;
		if (config.showProfit) {
			width = Math.max(client.font.width(TITLE),
					client.font.width(IncomeParser.format(DonutProfitClient.profit())) * 2);
		}
		if (config.showStreak) {
			width = Math.max(width, client.font.width("WIN STREAK: " + DonutProfitClient.streak()));
		}
		if (timerShown()) {
			width = Math.max(width, client.font.width(DonutProfitClient.timer.line(System.currentTimeMillis())));
		}
		if (auctionShown()) {
			String[] lines = auctionLines();
			// the first two lines stand next to the item icon
			width = Math.max(width, Math.max(client.font.width(lines[0]), client.font.width(lines[1])) + 20);
			width = Math.max(width, client.font.width(lines[2]));
		}
		return width + 12;
	}

	public static void draw(GuiGraphics graphics, int x, int y) {
		Minecraft client = Minecraft.getInstance();
		Config config = DonutProfitClient.config;
		int width = width();

		if (config.showProfit) {
			int color = DonutProfitClient.profit().signum() < 0 ? 0xFFFF5555 : 0xFF55FF55;
			graphics.fill(x, y, x + width, y + PROFIT_HEIGHT, 0x90000000);
			graphics.fill(x, y, x + 2, y + PROFIT_HEIGHT, color);
			graphics.drawString(client.font, TITLE, x + 7, y + 4, Theme.current().accent(), true);
			graphics.fill(x + 7, y + 14, x + width - 4, y + 15, 0x80AAAAAA);

			graphics.pose().pushMatrix();
			graphics.pose().translate(x + 7, y + 17);
			graphics.pose().scale(2.0F, 2.0F);
			graphics.drawString(client.font, IncomeParser.format(DonutProfitClient.profit()), 0, 0, color, true);
			graphics.pose().popMatrix();
		}

		if (config.showStreak) {
			int top = y + (config.showProfit ? PROFIT_HEIGHT + 2 : 0);
			graphics.fill(x, top, x + width, top + STREAK_HEIGHT, 0x90000000);
			graphics.fill(x, top, x + 2, top + STREAK_HEIGHT, 0xFFFFAA00);
			graphics.drawString(client.font, "WIN STREAK: " + DonutProfitClient.streak(), x + 7, top + 4, 0xFFFFAA00, true);
		}

		if (timerShown()) {
			int top = y + (config.showProfit ? PROFIT_HEIGHT + 2 : 0) + (config.showStreak ? STREAK_HEIGHT + 2 : 0);
			graphics.fill(x, top, x + width, top + TIMER_HEIGHT, 0x90000000);
			graphics.fill(x, top, x + 2, top + TIMER_HEIGHT, Theme.current().accent());
			graphics.drawString(client.font, DonutProfitClient.timer.line(System.currentTimeMillis()), x + 7, top + 4, 0xFFFFFFFF, true);
		}

		if (auctionShown()) {
			int top = y + height() - AUCTION_HEIGHT;
			graphics.fill(x, top, x + width, top + AUCTION_HEIGHT, 0x90000000);
			graphics.fill(x, top, x + 2, top + AUCTION_HEIGHT, Theme.current().accent());
			String[] lines = auctionLines();
			graphics.renderItem(ItemIcons.stack(DonutProfitClient.auction.itemId), x + 6, top + 5);
			graphics.drawString(client.font, lines[0], x + 27, top + 4, Theme.current().accent(), true);
			graphics.drawString(client.font, lines[1], x + 27, top + 15, 0xFFFFFFFF, true);
			graphics.drawString(client.font, lines[2], x + 7, top + 26, 0xFFFFFFFF, true);
		}
	}
}
