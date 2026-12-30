package de.donutprofit;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/** All transactions, one per line: time, amount (negative = spent), server message. */
public final class History {
	public record Entry(long time, BigDecimal amount, String text) {
	}

	private final Path file;
	private final List<Entry> entries = new ArrayList<>();

	public History(Path file) {
		this.file = file;
		if (!Files.exists(file)) return;
		try {
			for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
				String[] parts = line.split("\t", 3);
				if (parts.length < 3) continue;
				try {
					entries.add(new Entry(Long.parseLong(parts[0]), new BigDecimal(parts[1]), parts[2]));
				} catch (NumberFormatException ignored) {
					// skip a damaged line, keep the rest
				}
			}
		} catch (IOException e) {
			System.err.println("[Donut Profit] Could not read " + file + ": " + e);
		}
	}

	public void add(long time, BigDecimal amount, String text) {
		String clean = text.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
		entries.add(new Entry(time, amount, clean));
		try {
			Files.writeString(file, time + "\t" + amount.toPlainString() + "\t" + clean + "\n",
					StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			System.err.println("[Donut Profit] Could not save " + file + ": " + e);
		}
	}

	/** Oldest first. */
	public List<Entry> entries() {
		return entries;
	}
}
