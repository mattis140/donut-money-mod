package de.donutprofit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class HistoryScreen extends Screen {
	private static final DateTimeFormatter TIME =
			DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.systemDefault());
	private static final int ROW = 12;
	private static final int TOP = 68;

	/** 0 = all, 1 = income, -1 = spent */
	private int filter;
	private int scroll;

	public HistoryScreen() {
		super(Component.literal("Payment History"));
	}

	@Override
	protected void init() {
		int left = width / 2 - 125;
		addFilterButton("All", 0, left);
		addFilterButton("Income", 1, left + 85);
		addFilterButton("Spent", -1, left + 170);
		addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
				.bounds(width / 2 - 40, height - 28, 80, 20).build());
	}

	private void addFilterButton(String label, int value, int x) {
		addRenderableWidget(Button.builder(Component.literal(label), button -> {
			filter = value;
			scroll = 0;
		}).bounds(x, 24, 80, 20).build());
	}

	/** Newest first. */
	private List<History.Entry> shown() {
		List<History.Entry> all = DonutProfitClient.history.entries();
		List<History.Entry> result = new ArrayList<>();
		for (int i = all.size() - 1; i >= 0; i--) {
			if (filter == 0 || all.get(i).amount().signum() == filter) result.add(all.get(i));
		}
		return result;
	}

	private int visibleRows() {
		return Math.max(1, (height - TOP - 34) / ROW);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		List<History.Entry> list = shown();
		scroll = Math.max(0, Math.min(scroll, list.size() - visibleRows()));

		BigDecimal income = BigDecimal.ZERO;
		BigDecimal spent = BigDecimal.ZERO;
		for (History.Entry entry : DonutProfitClient.history.entries()) {
			if (entry.amount().signum() > 0) income = income.add(entry.amount());
			else spent = spent.add(entry.amount());
		}

		graphics.drawCenteredString(font, title, width / 2, 10, 0xFFFFFFFF);
		graphics.drawCenteredString(font, "Total income " + IncomeParser.format(income)
				+ "   Total spent " + IncomeParser.format(spent), width / 2, 52, 0xFFAAAAAA);

		if (list.isEmpty()) {
			graphics.drawCenteredString(font, "No transactions yet.", width / 2, TOP + 10, 0xFFAAAAAA);
			return;
		}

		int left = Math.max(8, width / 2 - 200);
		int textWidth = Math.min(400, width - 16) - 135;
		for (int i = scroll; i < Math.min(list.size(), scroll + visibleRows()); i++) {
			History.Entry entry = list.get(i);
			int y = TOP + (i - scroll) * ROW;
			int color = entry.amount().signum() < 0 ? 0xFFFF5555 : 0xFF55FF55;
			graphics.drawString(font, TIME.format(Instant.ofEpochMilli(entry.time())), left, y, 0xFFAAAAAA, true);
			graphics.drawString(font, IncomeParser.format(entry.amount()), left + 70, y, color, true);
			graphics.drawString(font, font.plainSubstrByWidth(entry.text(), textWidth), left + 135, y, 0xFFFFFFFF, true);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll -= (int) Math.signum(scrollY) * 3; // clamped in render
		scroll = Math.max(0, scroll);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
