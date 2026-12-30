package de.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
	private static final int ROW = 16;

	private static final int ACCENT = 0xFF66FFCC;
	private static final int BAR = 0xFF262A33;
	private static final int SETTINGS = 2;
	private static final String[] TABS = {"All", "Income", "Spent", "Settings"};
	private static final int[] FILTERS = {0, 1, -1, SETTINGS};

	/** 0 = all, 1 = income, -1 = spent, 2 = settings tab */
	private int filter;
	private int scroll;
	/** key binding that waits for a new key, or null */
	private KeyMapping waiting;

	public HistoryScreen() {
		super(Component.literal("DONUT PROFIT"));
	}

	private int panelWidth() {
		return Math.min(361, width - 16);
	}

	private int panelHeight() {
		return Math.min(212, height - 16);
	}

	private int left() {
		return (width - panelWidth()) / 2;
	}

	private int top() {
		return (height - panelHeight()) / 2;
	}

	private int visibleRows() {
		return Math.max(1, (panelHeight() - 51 - 26) / ROW);
	}

	/** Newest first. */
	private List<History.Entry> shown() {
		List<History.Entry> all = DonutProfitClient.history.entries();
		List<History.Entry> result = new ArrayList<>();
		for (int i = all.size() - 1; i >= 0; i--) {
			History.Entry entry = all.get(i);
			if (History.playerName(entry.text()) == null) continue; // only /pay
			if (filter == 0 || entry.amount().signum() == filter) result.add(entry);
		}
		return result;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.renderBackground(graphics, mouseX, mouseY, delta);
		int x = left();
		int y = top();
		int w = panelWidth();
		int h = panelHeight();
		graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, ACCENT);
		graphics.fill(x, y, x + w, y + h, 0xFF16181D);
		graphics.fill(x, y, x + w, y + 21, BAR);
		graphics.fill(x, y + h - 24, x + w, y + h, BAR);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		int x = left();
		int y = top();
		int w = panelWidth();
		int h = panelHeight();

		graphics.drawString(font, title, x + 10, y + 7, ACCENT, true);
		graphics.fill(x + w - 18, y + 3, x + w - 4, y + 17, 0xFFA83C3C);
		graphics.drawCenteredString(font, "x", x + w - 11, y + 5, 0xFFFFFFFF);

		for (int i = 0; i < TABS.length; i++) {
			int tabX = x + 10 + i * 64;
			boolean selected = filter == FILTERS[i];
			graphics.fill(tabX, y + 27, tabX + 60, y + 43, selected ? ACCENT : 0xFF3A3F4A);
			graphics.drawString(font, TABS[i], tabX + 30 - font.width(TABS[i]) / 2, y + 31,
					selected ? 0xFF10231D : 0xFFFFFFFF, false);
		}

		if (filter == SETTINGS) {
			renderSettings(graphics, x, y);
			return;
		}

		List<History.Entry> list = shown();
		scroll = Math.max(0, Math.min(scroll, list.size() - visibleRows()));
		if (list.isEmpty()) {
			graphics.drawCenteredString(font, "No payments yet.", x + w / 2, y + 66, 0xFFAAAAAA);
		}
		for (int i = scroll; i < Math.min(list.size(), scroll + visibleRows()); i++) {
			History.Entry entry = list.get(i);
			int rowY = y + 51 + (i - scroll) * ROW;
			if ((i - scroll) % 2 == 0) graphics.fill(x + 10, rowY, x + w - 10, rowY + ROW, 0xFF20242C);
			int color = entry.amount().signum() < 0 ? 0xFFFF5555 : 0xFF55FF55;
			graphics.drawString(font, TIME.format(Instant.ofEpochMilli(entry.time())), x + 14, rowY + 4, 0xFFAAAAAA, false);
			graphics.drawString(font, IncomeParser.format(entry.amount()), x + 82, rowY + 4, color, false);
			graphics.drawString(font, History.playerName(entry.text()), x + 150, rowY + 4, 0xFFFFFFFF, false);
		}

		BigDecimal income = BigDecimal.ZERO;
		BigDecimal spent = BigDecimal.ZERO;
		for (History.Entry entry : DonutProfitClient.history.entries()) {
			if (History.playerName(entry.text()) == null) continue;
			if (entry.amount().signum() > 0) income = income.add(entry.amount());
			else spent = spent.add(entry.amount());
		}
		String spentText = "Spent " + IncomeParser.format(spent);
		graphics.drawString(font, "Income " + IncomeParser.format(income), x + 10, y + h - 16, 0xFF55FF55, true);
		graphics.drawString(font, spentText, x + w - 10 - font.width(spentText), y + h - 16, 0xFFFF5555, true);
	}

	private static final String[] KEY_LABELS = {"Open menu", "Streak +1", "Streak reset"};

	private static KeyMapping[] keys() {
		return new KeyMapping[]{DonutProfitClient.historyKey, DonutProfitClient.streakUpKey,
				DonutProfitClient.streakResetKey};
	}

	private void renderSettings(GuiGraphics graphics, int x, int y) {
		Config config = DonutProfitClient.config;
		String[] labels = {
				"HUD: " + onOff(config.visible),
				"Profit: " + onOff(config.showProfit),
				"Win Streak: " + onOff(config.showStreak),
				"Move HUD",
				"Debug: " + onOff(DonutProfitClient.debug)
		};
		for (int i = 0; i < labels.length; i++) {
			drawButton(graphics, x + 10, y + 52 + i * 22, 140, labels[i]);
		}

		KeyMapping[] keys = keys();
		for (int i = 0; i < keys.length; i++) {
			int rowY = y + 52 + i * 22;
			graphics.drawString(font, KEY_LABELS[i], x + 170, rowY + 5, 0xFFFFFFFF, false);
			String key = keys[i] == waiting ? "> ? <" : keys[i].getTranslatedKeyMessage().getString();
			drawButton(graphics, x + 265, rowY, 80, font.plainSubstrByWidth(key, 74));
		}
		graphics.drawString(font, waiting == null ? "Click a key to change it" : "Press a key (ESC cancels)",
				x + 170, y + 125, 0xFFAAAAAA, false);
		graphics.drawString(font, "Debug writes money messages to latest.log", x + 10, y + 170, 0xFFAAAAAA, false);
	}

	private static String onOff(boolean value) {
		return value ? "On" : "Off";
	}

	private void drawButton(GuiGraphics graphics, int x, int y, int w, String label) {
		graphics.fill(x, y, x + w, y + 18, 0xFF3A3F4A);
		graphics.drawString(font, label, x + w / 2 - font.width(label) / 2, y + 5, 0xFFFFFFFF, false);
	}

	private boolean clickSettings(MouseButtonEvent event) {
		int x = left();
		int y = top() + 52;
		Config config = DonutProfitClient.config;
		KeyMapping[] keys = keys();
		for (int i = 0; i < keys.length; i++) {
			if (inside(event, x + 265, y + i * 22, 80, 18)) {
				waiting = keys[i];
				return true;
			}
		}
		for (int i = 0; i < 5; i++) {
			if (!inside(event, x + 10, y + i * 22, 140, 18)) continue;
			switch (i) {
				case 0 -> config.visible = !config.visible;
				case 1 -> config.showProfit = !config.showProfit;
				case 2 -> config.showStreak = !config.showStreak;
				case 3 -> minecraft.setScreen(new MoveScreen());
				default -> DonutProfitClient.debug = !DonutProfitClient.debug;
			}
			config.save();
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (waiting == null) return super.keyPressed(event);
		if (!event.isEscape()) {
			waiting.setKey(InputConstants.getKey(event));
			KeyMapping.resetMapping();
			minecraft.options.save();
		}
		waiting = null;
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			int x = left();
			int y = top();
			if (inside(event, x + panelWidth() - 18, y + 3, 14, 14)) {
				onClose();
				return true;
			}
			for (int i = 0; i < TABS.length; i++) {
				if (inside(event, x + 10 + i * 64, y + 27, 60, 16)) {
					filter = FILTERS[i];
					waiting = null;
					scroll = 0;
					return true;
				}
			}
			if (filter == SETTINGS && clickSettings(event)) return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private static boolean inside(MouseButtonEvent event, int x, int y, int w, int h) {
		return event.x() >= x && event.x() < x + w && event.y() >= y && event.y() < y + h;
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
