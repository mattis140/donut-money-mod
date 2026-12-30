package de.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Locale;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class DonutProfitClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("donutprofit");
	public static Config config;
	public static History history;

	private static IncomeParser parser;
	private static IncomeParser spentParser;
	private static BigDecimal profit = BigDecimal.ZERO;
	private static String lastLine = "";
	private static long lastTime;
	private static Screen pendingScreen;
	private static boolean debug;
	private static int streak; // not saved, starts at 0 with every game start

	public static BigDecimal profit() {
		return profit;
	}

	public static int streak() {
		return streak;
	}

	@Override
	public void onInitializeClient() {
		config = Config.load();
		history = new History(FabricLoader.getInstance().getConfigDir().resolve("donutprofit-history.tsv"));
		parser = new IncomeParser(config.patterns);
		spentParser = new IncomeParser(config.spentPatterns);

		// chat and action bar messages sent by the server
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> onMessage(message.getString(), overlay));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("donutprofit", "profit"),
				(graphics, tickCounter) -> {
					Minecraft client = Minecraft.getInstance();
					if (config.visible && !client.options.hideGui && !(client.screen instanceof MoveScreen)) {
						ProfitHud.draw(graphics, config.x, config.y);
					}
				});

		// default key H, can be changed under Options > Controls
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutprofit", "main"));
		KeyMapping historyKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.donutprofit.history", InputConstants.Type.KEYSYM, InputConstants.KEY_H, category));
		KeyMapping streakUpKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.donutprofit.streak_up", InputConstants.Type.KEYSYM, InputConstants.KEY_J, category));
		KeyMapping streakResetKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.donutprofit.streak_reset", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));

		// opened one tick later, otherwise closing the chat would close the screen again
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (streakUpKey.consumeClick()) streak++;
			while (streakResetKey.consumeClick()) streak = 0;
			while (historyKey.consumeClick()) {
				if (client.screen == null) pendingScreen = new HistoryScreen();
			}
			if (pendingScreen != null) {
				client.setScreen(pendingScreen);
				pendingScreen = null;
			}
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
				literal("profit")
						.then(literal("reset").executes(context -> {
							profit = BigDecimal.ZERO;
							return reply(context.getSource(), "Profit reset.");
						}))
						.then(literal("hide").executes(context -> setVisible(context.getSource(), false)))
						.then(literal("show").executes(context -> setVisible(context.getSource(), true)))
						.then(literal("move").executes(context -> {
							pendingScreen = new MoveScreen();
							return 1;
						}))
						.then(literal("debug").executes(context -> {
							debug = !debug;
							return reply(context.getSource(), "Debug " + (debug ? "on" : "off") + ".");
						}))));
	}

	private static int setVisible(FabricClientCommandSource source, boolean visible) {
		config.visible = visible;
		config.save();
		return reply(source, visible ? "HUD shown." : "HUD hidden.");
	}

	private static int reply(FabricClientCommandSource source, String text) {
		source.sendFeedback(Component.literal("[Donut Profit] " + text));
		return 1;
	}

	private static void onMessage(String raw, boolean overlay) {
		ServerData server = Minecraft.getInstance().getCurrentServer();
		if (server == null || !server.ip.toLowerCase(Locale.ROOT).contains("donutsmp")) return;

		String line = ChatFormatting.stripFormatting(raw).trim();
		if (debug && line.contains("$")) {
			LOGGER.info("[{}] '{}'", overlay ? "actionbar" : "chat", line);
		}

		BigDecimal amount = parser.parse(line);
		if (amount == null) {
			BigDecimal spent = spentParser.parse(line);
			if (spent == null) return;
			amount = spent.negate();
		}

		// the action bar can send the same text again while it is visible
		long now = System.currentTimeMillis();
		boolean repeat = overlay && line.equals(lastLine) && now - lastTime < 3000;
		lastLine = line;
		lastTime = now;
		if (!repeat) {
			profit = profit.add(amount);
			history.add(now, amount, line);
		}
	}
}
