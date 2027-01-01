package de.donutprofit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Saved settings. The profit itself is not saved, so closing the game resets it. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donutprofit.json");

	private static final int PATTERN_VERSION = 2;

	public int patternVersion;
	public int x = 4;
	public int y = 40;
	public boolean visible = true;
	public boolean showProfit = true;
	public boolean showStreak = true;
	public boolean showAuction = true;
	public boolean showTimer = true;
	public int theme;
	public boolean soundPayment = true;
	public boolean soundBid = true;
	public boolean soundAuction = true;
	public boolean soundTimer = true;
	public List<String> patterns = new ArrayList<>(IncomeParser.defaultPatterns());
	public List<String> spentPatterns = new ArrayList<>(IncomeParser.defaultSpentPatterns());

	public static Config load() {
		if (Files.exists(FILE)) {
			try {
				Config config = GSON.fromJson(Files.readString(FILE), Config.class);
				if (config != null && config.patterns != null && config.spentPatterns != null) {
					new IncomeParser(config.patterns); // throws if a regex is broken
					new IncomeParser(config.spentPatterns);
					if (config.patternVersion < PATTERN_VERSION) {
						// saved by an older mod version: take over the new patterns
						config.patterns = new ArrayList<>(IncomeParser.defaultPatterns());
						config.spentPatterns = new ArrayList<>(IncomeParser.defaultSpentPatterns());
						config.patternVersion = PATTERN_VERSION;
						config.save();
					}
					return config;
				}
			} catch (IOException | RuntimeException e) {
				DonutProfitClient.LOGGER.error("Could not read {}, using defaults", FILE, e);
				return new Config(); // keep the broken file so it can be fixed
			}
		}
		Config config = new Config();
		config.patternVersion = PATTERN_VERSION;
		config.save();
		return config;
	}

	public void save() {
		try {
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			DonutProfitClient.LOGGER.error("Could not save {}", FILE, e);
		}
	}
}
