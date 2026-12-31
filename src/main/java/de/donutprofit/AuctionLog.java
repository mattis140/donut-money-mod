package de.donutprofit;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/** All finished auctions, one per line. */
public final class AuctionLog {
	/** winner is empty if nobody reached the start bid */
	public record Result(long time, String item, String winner, List<Auction.Bid> bids, List<Auction.Bid> sent,
			String itemId) {
		public BigDecimal winnerBid() {
			return bids.stream().filter(b -> b.player().equals(winner)).map(Auction.Bid::total)
					.findFirst().orElse(BigDecimal.ZERO);
		}

		/** Everything the bidders paid. */
		public BigDecimal collected() {
			return bids.stream().map(Auction.Bid::total).reduce(BigDecimal.ZERO, BigDecimal::add);
		}
	}

	private final Path file;
	private final List<Result> results = new ArrayList<>();

	public AuctionLog(Path file) {
		this.file = file;
		if (!Files.exists(file)) return;
		try {
			for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
				String[] parts = line.split("\t", -1);
				if (parts.length < 5) continue;
				try {
					results.add(new Result(Long.parseLong(parts[0]), parts[1], parts[2], read(parts[3]), read(parts[4]),
							parts.length > 5 ? parts[5] : ""));
				} catch (RuntimeException ignored) {
					// skip a damaged line, keep the rest
				}
			}
		} catch (IOException e) {
			System.err.println("[Donut Profit] Could not read " + file + ": " + e);
		}
	}

	public void add(Result result) {
		results.add(result);
		String line = result.time() + "\t" + result.item().replace('\t', ' ').replace('\n', ' ') + "\t"
				+ result.winner() + "\t" + write(result.bids()) + "\t" + write(result.sent()) + "\t" + result.itemId() + "\n";
		try {
			Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			System.err.println("[Donut Profit] Could not save " + file + ": " + e);
		}
	}

	/** Oldest first. */
	public List<Result> results() {
		return results;
	}

	private static String write(List<Auction.Bid> bids) {
		List<String> parts = new ArrayList<>();
		for (Auction.Bid bid : bids) parts.add(bid.player() + "=" + bid.total().toPlainString());
		return String.join(";", parts);
	}

	private static List<Auction.Bid> read(String text) {
		List<Auction.Bid> bids = new ArrayList<>();
		for (String part : text.split(";")) {
			if (part.isEmpty()) continue;
			int split = part.lastIndexOf('=');
			bids.add(new Auction.Bid(part.substring(0, split), new BigDecimal(part.substring(split + 1))));
		}
		return bids;
	}
}
