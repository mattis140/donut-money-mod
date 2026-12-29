package de.donutprofit;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds income in server messages. No Minecraft imports, so it can be tested alone. */
public final class IncomeParser {
	private static final String NAME = "\\.?\\w{1,16}";
	private static final String MONEY = "\\$ ?(?<amount>\\d[\\d,]*(?:\\.\\d+)?[KMBTkmbt]?)";

	/** Every pattern must match the whole line, so public chat ("Name: ...") is never counted. */
	public static List<String> defaultPatterns() {
		return List.of(
				// auction house sale
				NAME + " bought your .+ for " + MONEY,
				// order delivery
				"You delivered .+ and received " + MONEY,
				// received /pay (two known wordings)
				NAME + " paid you " + MONEY + "(?: \\(.*\\))?",
				"You were paid " + MONEY + " by " + NAME,
				// /sell
				"\\+?" + MONEY
		);
	}

	/** Money you spend. If the line shows a tax, it is added to the amount. */
	public static List<String> defaultSpentPatterns() {
		String tax = "(?: \\(\\+\\$ ?(?<tax>\\d[\\d,]*(?:\\.\\d+)?[KMBTkmbt]?) tax\\))?";
		return List.of(
				"You paid " + NAME + " " + MONEY + tax,
				// auction house (and probably shop) purchases
				"You bought .+ for " + MONEY + tax,
				"You added " + MONEY + " to .+ bounty\\.?" + tax
		);
	}

	private final List<Pattern> patterns;

	public IncomeParser(List<String> regexes) {
		patterns = regexes.stream().map(Pattern::compile).toList();
	}

	/** Returns the amount (plus tax if shown), or null if no pattern matches. */
	public BigDecimal parse(String line) {
		for (Pattern pattern : patterns) {
			Matcher matcher = pattern.matcher(line.trim());
			if (matcher.matches()) {
				BigDecimal amount = toNumber(matcher.group("amount"));
				if (pattern.namedGroups().containsKey("tax") && matcher.group("tax") != null) {
					amount = amount.add(toNumber(matcher.group("tax")));
				}
				return amount;
			}
		}
		return null;
	}

	static BigDecimal toNumber(String text) {
		String value = text.replace(",", "").toUpperCase();
		int power = "KMBT".indexOf(value.charAt(value.length() - 1)) + 1;
		if (power > 0) value = value.substring(0, value.length() - 1);
		return new BigDecimal(value).scaleByPowerOfTen(power * 3);
	}

	public static String format(BigDecimal amount) {
		String sign = amount.signum() < 0 ? "-" : "+";
		amount = amount.abs();
		String[] units = {"", "K", "M", "B", "T"};
		int unit = 0;
		BigDecimal thousand = BigDecimal.valueOf(1000);
		while (unit < units.length - 1 && amount.compareTo(thousand) >= 0) {
			amount = amount.movePointLeft(3);
			unit++;
		}
		amount = amount.setScale(2, java.math.RoundingMode.DOWN);
		String number = amount.signum() == 0 ? "0" : amount.stripTrailingZeros().toPlainString();
		return sign + "$" + number + units[unit];
	}
}
