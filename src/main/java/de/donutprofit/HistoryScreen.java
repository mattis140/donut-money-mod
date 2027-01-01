package de.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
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

	private static final int SETTINGS = 2;
	private static final int AUCTION = 3;
	private static final int TIMER = 4;
	private static final String[] TABS = {"All", "Income", "Spent", "Timer", "Auction", "Settings"};
	private static final int[] FILTERS = {0, 1, -1, TIMER, AUCTION, SETTINGS};

	/** 0 = all, 1 = income, -1 = spent, 2 = settings, 3 = auction, 4 = timer */
	private int filter;
	private int scroll;
	/** key binding that waits for a new key, or null */
	private KeyMapping waiting;

	// kept while the game runs, so the inputs survive closing the window
	private static String itemInput = "";
	private static String itemId = "";
	private static String amountInput = "1";
	private static String bidInput = "1k";
	private static String minutesInput = "5";
	private EditBox amountBox;
	private EditBox bidBox;
	private EditBox minutesBox;
	private String error = "";
	private static String timerName = "";
	private static String timerMinutes = "5";
	private EditBox timerNameBox;
	private EditBox timerMinutesBox;
	private String timerError = "";
	/** 0 = general settings, 1 = themes and sounds */
	private int settingsPage;
	/** 0 = current auction, 1 = list of past auctions, 2 = one past auction */
	private int auctionView;
	private AuctionLog.Result selected;

	@Override
	protected void init() {
		amountBox = input(1, amountInput, "Amount", value -> amountInput = value);
		bidBox = input(2, bidInput, "Start bid", value -> bidInput = value);
		minutesBox = input(3, minutesInput, "Minutes", value -> minutesInput = value);
		timerNameBox = input(0, timerName, "Name", value -> timerName = value);
		timerMinutesBox = input(1, timerMinutes, "Minutes", value -> timerMinutes = value);
		updateInputs();
	}

	private EditBox input(int row, String value, String name, java.util.function.Consumer<String> onChange) {
		EditBox box = new EditBox(font, left() + 90, top() + 54 + row * 24, 160, 18, Component.literal(name));
		box.setMaxLength(30);
		box.setValue(value);
		box.setResponder(onChange);
		return addRenderableWidget(box);
	}

	private void updateInputs() {
		boolean show = filter == AUCTION && auctionView == 0 && DonutProfitClient.auction == null;
		amountBox.visible = show;
		bidBox.visible = show;
		minutesBox.visible = show;
		boolean showTimer = filter == TIMER && DonutProfitClient.timer == null;
		timerNameBox.visible = showTimer;
		timerMinutesBox.visible = showTimer;
		if (!show && !showTimer) setFocused(null);
	}

	private void startAuction() {
		String item = itemInput;
		String amount = amountInput.trim();
		String bid = bidInput.trim();
		String minutes = minutesInput.trim();
		if (item.isEmpty()) {
			error = "Choose an item.";
		} else if (!amount.matches("[1-9]\\d{0,4}")) {
			error = "Amount: 1 to 99999.";
		} else if (!bid.matches("\\d{1,12}(\\.\\d{1,3})?[kKmMbB]?")) {
			error = "Start bid like 500, 10k or 1.5m (use a dot).";
		} else if (!minutes.matches("[1-9]\\d{0,2}")) {
			error = "Minutes: 1 to 999.";
		} else {
			error = "";
			DonutProfitClient.auction = new Auction(item, itemId, Integer.parseInt(amount), IncomeParser.toNumber(bid), Integer.parseInt(minutes),
					System.currentTimeMillis());
			updateInputs();
		}
	}

	private void renderTimer(GuiGraphics graphics, int x, int y) {
		CountdownTimer timer = DonutProfitClient.timer;
		// the timer ran out while this window was open
		if (timer == null && !timerNameBox.visible) updateInputs();
		if (timer == null) {
			graphics.drawString(font, "Name", x + 10, y + 59, 0xFFFFFFFF, false);
			graphics.drawString(font, "Minutes", x + 10, y + 83, 0xFFFFFFFF, false);
			drawButton(graphics, x + 90, y + 106, 80, "Start");
			graphics.drawString(font, timerError, x + 10, y + 132, 0xFFFF5555, false);
			return;
		}
		graphics.drawString(font, timer.line(System.currentTimeMillis()), x + 10, y + 59, Theme.current().accent(), false);
		drawButton(graphics, x + 10, y + 78, 80, "Stop");
	}

	private boolean clickTimer(MouseButtonEvent event) {
		int x = left();
		int y = top();
		if (DonutProfitClient.timer != null) {
			if (!inside(event, x + 10, y + 78, 80, 18)) return false;
			DonutProfitClient.timer = null;
		} else {
			if (!inside(event, x + 90, y + 106, 80, 18)) return false;
			if (!timerMinutes.trim().matches("[1-9]\\d{0,2}")) {
				timerError = "Minutes: 1 to 999.";
				return true;
			}
			timerError = "";
			DonutProfitClient.timer = CountdownTimer.start(timerName, Integer.parseInt(timerMinutes.trim()),
					System.currentTimeMillis());
		}
		updateInputs();
		return true;
	}

	private void renderAuction(GuiGraphics graphics, int x, int y) {
		if (auctionView != 0) {
			renderPast(graphics, x, y);
			return;
		}
		Auction auction = DonutProfitClient.auction;
		if (auction == null) {
			String[] labels = {"Item", "Amount", "Start bid", "Minutes"};
			for (int i = 0; i < labels.length; i++) {
				graphics.drawString(font, labels[i], x + 10, y + 59 + i * 24, 0xFFFFFFFF, false);
			}
			drawButton(graphics, x + 90, y + 54, 160, itemId.isEmpty() ? "Choose item..." : "");
			if (!itemId.isEmpty()) {
				graphics.renderItem(ItemIcons.stack(itemId), x + 93, y + 55);
				graphics.drawString(font, font.plainSubstrByWidth(itemInput, 134), x + 113, y + 59, 0xFFFFFFFF, false);
			}
			drawButton(graphics, x + 90, y + 150, 80, "Start");
			drawButton(graphics, x + 180, y + 150, 80, "History");
			graphics.drawString(font, error, x + 10, y + 174, 0xFFFF5555, false);
			graphics.drawString(font, "No refunds - tell bidders before they pay.", x + 10, y + 194, 0xFFFFAA00, false);
			return;
		}

		long now = System.currentTimeMillis();
		boolean running = auction.running(now);
		graphics.renderItem(ItemIcons.stack(auction.itemId), x + 10, y + 47);
		graphics.drawString(font, font.plainSubstrByWidth(auction.label(), 220), x + 30, y + 52, Theme.current().accent(), false);
		graphics.drawString(font, running ? "Time left: " + auction.timeLeft(now) : "Auction ended",
				x + 10, y + 65, 0xFFFFFFFF, false);
		Auction.Bid leader = auction.leader();
		String top = leader == null ? "No bid of at least " + Auction.money(auction.startBid) + " yet"
				: (running ? "Highest bidder: " : "Winner: ") + leader.player() + " (" + Auction.money(leader.total()) + ")";
		graphics.drawString(font, top, x + 10, y + 78, 0xFF55FF55, false);
		drawButton(graphics, x + panelWidth() - 90, y + 52, 80, running ? "Stop" : "New");
		drawButton(graphics, x + panelWidth() - 90, y + 74, 80, "History");

		List<Auction.Bid> others = auction.others();
		graphics.drawString(font, "Other bidders:", x + 10, y + 96, 0xFFAAAAAA, false);
		int rows = Math.max(1, (panelHeight() - 110 - 8) / 12);
		scroll = Math.max(0, Math.min(scroll, others.size() - rows));
		for (int i = scroll; i < Math.min(others.size(), scroll + rows); i++) {
			Auction.Bid bid = others.get(i);
			graphics.drawString(font, bid.player(), x + 10, y + 110 + (i - scroll) * 12, 0xFFFFFFFF, false);
			graphics.drawString(font, Auction.money(bid.total()), x + 140, y + 110 + (i - scroll) * 12, 0xFFFFAA00, false);
		}
	}

	private void renderPast(GuiGraphics graphics, int x, int y) {
		drawButton(graphics, x + panelWidth() - 90, y + 50, 80, "Back");
		int rows = Math.max(1, (panelHeight() - 100 - 6) / 12);
		if (auctionView == 1) {
			List<AuctionLog.Result> results = DonutProfitClient.auctionLog.results();
			graphics.drawString(font, "Past auctions - click one", x + 10, y + 55, 0xFFFFFFFF, false);
			if (results.isEmpty()) graphics.drawString(font, "No auctions yet.", x + 10, y + 80, 0xFFAAAAAA, false);
			scroll = Math.max(0, Math.min(scroll, results.size() - rows - 2));
			for (int i = scroll; i < Math.min(results.size(), scroll + rows + 2); i++) {
				AuctionLog.Result result = results.get(results.size() - 1 - i); // newest first
				int rowY = y + 76 + (i - scroll) * 12;
				graphics.drawString(font, TIME.format(Instant.ofEpochMilli(result.time())), x + 10, rowY, 0xFFAAAAAA, false);
				graphics.drawString(font, font.plainSubstrByWidth(result.item(), 80), x + 80, rowY, Theme.current().accent(), false);
				String winner = result.winner().isEmpty() ? "no winner"
						: result.winner() + " " + Auction.money(result.winnerBid());
				graphics.drawString(font, font.plainSubstrByWidth(winner, panelWidth() - 175), x + 165, rowY, 0xFF55FF55, false);
			}
			return;
		}

		graphics.renderItem(ItemIcons.stack(selected.itemId()), x + 10, y + 47);
		graphics.drawString(font, font.plainSubstrByWidth(selected.item(), 220), x + 30, y + 52, Theme.current().accent(), false);
		graphics.drawString(font, selected.winner().isEmpty() ? "No winner"
				: "Winner: " + selected.winner() + " with " + Auction.money(selected.winnerBid()), x + 10, y + 65, 0xFF55FF55, false);
		graphics.drawString(font, "Collected: " + Auction.money(selected.collected()), x + 10, y + 78, 0xFFFFFFFF, false);
		List<String> lines = new ArrayList<>();
		for (Auction.Bid bid : selected.bids()) lines.add(bid.player() + " paid " + Auction.money(bid.total()));
		for (Auction.Bid bid : selected.sent()) lines.add("You paid " + bid.player() + " " + Auction.money(bid.total()));
		scroll = Math.max(0, Math.min(scroll, lines.size() - rows));
		for (int i = scroll; i < Math.min(lines.size(), scroll + rows); i++) {
			graphics.drawString(font, lines.get(i), x + 10, y + 96 + (i - scroll) * 12, 0xFFFFFFFF, false);
		}
	}

	private void showAuctionView(int view) {
		auctionView = view;
		scroll = 0;
		updateInputs();
	}

	private boolean clickPast(MouseButtonEvent event) {
		int x = left();
		int y = top();
		if (inside(event, x + panelWidth() - 90, y + 50, 80, 18)) {
			showAuctionView(auctionView - 1);
			return true;
		}
		if (auctionView != 1) return false;
		List<AuctionLog.Result> results = DonutProfitClient.auctionLog.results();
		int rows = Math.max(1, (panelHeight() - 100 - 6) / 12) + 2;
		for (int i = scroll; i < Math.min(results.size(), scroll + rows); i++) {
			if (inside(event, x + 10, y + 74 + (i - scroll) * 12, panelWidth() - 20, 12)) {
				selected = results.get(results.size() - 1 - i);
				showAuctionView(2);
				return true;
			}
		}
		return false;
	}

	private boolean clickAuction(MouseButtonEvent event) {
		int x = left();
		int y = top();
		if (auctionView != 0) return clickPast(event);
		Auction auction = DonutProfitClient.auction;
		if (auction == null) {
			if (inside(event, x + 90, y + 54, 160, 18)) {
				minecraft.setScreen(new ItemPickerScreen(this, (id, name) -> {
					itemId = id;
					itemInput = name;
				}));
				return true;
			}
			if (inside(event, x + 180, y + 150, 80, 18)) {
				showAuctionView(1);
				return true;
			}
			if (!inside(event, x + 90, y + 150, 80, 18)) return false;
			startAuction();
			return true;
		}
		if (inside(event, x + panelWidth() - 90, y + 74, 80, 18)) {
			showAuctionView(1);
			return true;
		}
		if (!inside(event, x + panelWidth() - 90, y + 52, 80, 18)) return false;
		long now = System.currentTimeMillis();
		if (auction.running(now)) {
			auction.stop(now);
			DonutProfitClient.saveAuction();
		} else {
			DonutProfitClient.saveAuction();
			DonutProfitClient.auction = null;
			updateInputs();
		}
		scroll = 0;
		return true;
	}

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
		graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, Theme.current().accent());
		graphics.fill(x, y, x + w, y + h, Theme.current().panel());
		graphics.fill(x, y, x + w, y + 21, Theme.current().bar());
		graphics.fill(x, y + h - 24, x + w, y + h, Theme.current().bar());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		int x = left();
		int y = top();
		int w = panelWidth();
		int h = panelHeight();

		// small credit in the bottom right corner, on every tab
		String credit = "made by mattis140";
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + w - 3, y + h - 7);
		graphics.pose().scale(0.75F, 0.75F);
		graphics.drawString(font, credit, -font.width(credit), 0, 0xFF888888, false);
		graphics.pose().popMatrix();

		graphics.drawString(font, title, x + 10, y + 7, Theme.current().accent(), true);
		graphics.fill(x + w - 18, y + 3, x + w - 4, y + 17, 0xFFA83C3C);
		graphics.drawCenteredString(font, "x", x + w - 11, y + 5, 0xFFFFFFFF);

		for (int i = 0; i < TABS.length; i++) {
			int tabX = x + 10 + i * 56;
			boolean selected = filter == FILTERS[i];
			graphics.fill(tabX, y + 27, tabX + 54, y + 43, selected ? Theme.current().accent() : Theme.current().button());
			graphics.drawString(font, TABS[i], tabX + 27 - font.width(TABS[i]) / 2, y + 31,
					selected ? 0xFF10231D : 0xFFFFFFFF, false);
		}

		if (filter == SETTINGS) {
			renderSettings(graphics, x, y);
			return;
		}

		if (filter == TIMER) {
			renderTimer(graphics, x, y);
			return;
		}

		if (filter == AUCTION) {
			renderAuction(graphics, x, y);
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
			if ((i - scroll) % 2 == 0) graphics.fill(x + 10, rowY, x + w - 10, rowY + ROW, Theme.current().row());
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
		if (settingsPage == 1) {
			String[] style = styleLabels();
			for (int i = 0; i < style.length; i++) {
				drawButton(graphics, x + 10, y + 52 + i * 22, 180, style[i]);
			}
			drawButton(graphics, x + 265, y + 52, 80, "Back");
			return;
		}
		drawButton(graphics, x + 170, y + 142, 175, "Themes & Sounds");
		String[] labels = {
				"HUD: " + onOff(config.visible),
				"Profit: " + onOff(config.showProfit),
				"Win Streak: " + onOff(config.showStreak),
				"Auction HUD: " + onOff(config.showAuction),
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
		graphics.drawString(font, "Debug writes money messages to latest.log", x + 10, y + 192, 0xFFAAAAAA, false);
	}

	private static String[] styleLabels() {
		Config config = DonutProfitClient.config;
		return new String[]{
				"Theme: " + Theme.current().name(),
				"Payment sound: " + onOff(config.soundPayment),
				"New bid sound: " + onOff(config.soundBid),
				"Auction end sound: " + onOff(config.soundAuction),
				"Timer sound: " + onOff(config.soundTimer),
				"Timer HUD: " + onOff(config.showTimer)
		};
	}

	private boolean clickStyle(MouseButtonEvent event) {
		int x = left();
		int y = top() + 52;
		Config config = DonutProfitClient.config;
		if (inside(event, x + 265, y, 80, 18)) {
			settingsPage = 0;
			return true;
		}
		for (int i = 0; i < 6; i++) {
			if (!inside(event, x + 10, y + i * 22, 180, 18)) continue;
			// switching a sound on plays it once as a preview
			switch (i) {
				case 0 -> config.theme = Math.floorMod(config.theme + 1, 5);
				case 1 -> { config.soundPayment = !config.soundPayment; Sounds.payment(); }
				case 2 -> { config.soundBid = !config.soundBid; Sounds.newBid(); }
				case 3 -> { config.soundAuction = !config.soundAuction; Sounds.auctionEnd(); }
				case 4 -> { config.soundTimer = !config.soundTimer; Sounds.timerEnd(); }
				default -> config.showTimer = !config.showTimer;
			}
			config.save();
			return true;
		}
		return false;
	}

	private static String onOff(boolean value) {
		return value ? "On" : "Off";
	}

	private void drawButton(GuiGraphics graphics, int x, int y, int w, String label) {
		graphics.fill(x, y, x + w, y + 18, Theme.current().button());
		graphics.drawString(font, label, x + w / 2 - font.width(label) / 2, y + 5, 0xFFFFFFFF, false);
	}

	private boolean clickSettings(MouseButtonEvent event) {
		int x = left();
		int y = top() + 52;
		Config config = DonutProfitClient.config;
		if (settingsPage == 1) return clickStyle(event);
		if (inside(event, x + 170, y + 90, 175, 18)) {
			settingsPage = 1;
			waiting = null;
			return true;
		}
		KeyMapping[] keys = keys();
		for (int i = 0; i < keys.length; i++) {
			if (inside(event, x + 265, y + i * 22, 80, 18)) {
				waiting = keys[i];
				return true;
			}
		}
		for (int i = 0; i < 6; i++) {
			if (!inside(event, x + 10, y + i * 22, 140, 18)) continue;
			switch (i) {
				case 0 -> config.visible = !config.visible;
				case 1 -> config.showProfit = !config.showProfit;
				case 2 -> config.showStreak = !config.showStreak;
				case 3 -> config.showAuction = !config.showAuction;
				case 4 -> minecraft.setScreen(new MoveScreen());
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
				if (inside(event, x + 10 + i * 56, y + 27, 54, 16)) {
					filter = FILTERS[i];
					waiting = null;
					auctionView = 0;
					settingsPage = 0;
					updateInputs();
					scroll = 0;
					return true;
				}
			}
			if (filter == SETTINGS && clickSettings(event)) return true;
			if (filter == AUCTION && clickAuction(event)) return true;
			if (filter == TIMER && clickTimer(event)) return true;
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
