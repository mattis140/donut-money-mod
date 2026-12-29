package de.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class ProfitHud {
	private static final String TITLE = "PROFIT OF THE DAY";
	public static final int HEIGHT = 34;

	public static int width() {
		Minecraft client = Minecraft.getInstance();
		int title = client.font.width(TITLE);
		int amount = client.font.width(IncomeParser.format(DonutProfitClient.profit())) * 2;
		return Math.max(title, amount) + 12;
	}

	public static void draw(GuiGraphics graphics, int x, int y) {
		Minecraft client = Minecraft.getInstance();
		int width = width();
		int color = DonutProfitClient.profit().signum() < 0 ? 0xFFFF5555 : 0xFF55FF55;

		graphics.fill(x, y, x + width, y + HEIGHT, 0x90000000);
		graphics.fill(x, y, x + 2, y + HEIGHT, color);
		graphics.drawString(client.font, TITLE, x + 7, y + 4, 0xFF66FFCC, true);
		graphics.fill(x + 7, y + 14, x + width - 4, y + 15, 0x80AAAAAA);

		graphics.pose().pushMatrix();
		graphics.pose().translate(x + 7, y + 17);
		graphics.pose().scale(2.0F, 2.0F);
		graphics.drawString(client.font, IncomeParser.format(DonutProfitClient.profit()), 0, 0, color, true);
		graphics.pose().popMatrix();
	}
}
