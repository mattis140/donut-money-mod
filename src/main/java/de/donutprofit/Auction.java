package de.donutprofit;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One auction you host. Players bid by paying you; several payments add up. */
public final class Auction {
	public record Bid(String player, BigDecimal total) {
	}

	public final String item;
	public final String itemId;
	public final int amount;
	public final BigDecimal startBid;
	private final long start;
	private long end;
	private boolean saved;
	/** what you paid to others while the auction was running */
	private final Map<String, BigDecimal> sent = new LinkedHashMap<>();
	private final Map<String, BigDecimal> totals = new LinkedHashMap<>();
	/** first player to reach the highest total wins a tie */
	private Bid leader;

	public Auction(String item, String itemId, int amount, BigDecimal startBid, int minutes, long now) {
		this.item = item;
		this.itemId = itemId;
		this.amount = amount;
		this.startBid = startBid;
		this.start = now;
		this.end = now + minutes * 60_000L;
	}

	/** "64x Diamond" */
	public String label() {
		return amount > 1 ? amount + "x " + item : item;
	}

	public boolean running(long now) {
		return now < end;
	}

	public void stop(long now) {
		end = Math.min(end, now);
	}

	public void payment(String player, BigDecimal amount, long now) {
		if (!running(now)) return;
		BigDecimal total = totals.merge(player, amount, BigDecimal::add);
		if (total.compareTo(startBid) >= 0 && (leader == null || total.compareTo(leader.total()) > 0)) {
			leader = new Bid(player, total);
		}
	}

	public void sent(String player, BigDecimal amount) {
		sent.merge(player, amount, BigDecimal::add);
	}

	/** The result for the auction history, only the first time it is asked for. */
	public AuctionLog.Result finish() {
		if (saved) return null;
		saved = true;
		List<Bid> bids = new ArrayList<>();
		totals.forEach((player, total) -> bids.add(new Bid(player, total)));
		bids.sort((a, b) -> b.total().compareTo(a.total()));
		List<Bid> paid = new ArrayList<>();
		sent.forEach((player, total) -> paid.add(new Bid(player, total)));
		return new AuctionLog.Result(start, label(), leader == null ? "" : leader.player(), bids, paid, itemId);
	}

	/** Highest bidder, or null if nobody reached the start bid. */
	public Bid leader() {
		return leader;
	}

	/** Everyone except the leader, highest first. They do not get their money back. */
	public List<Bid> others() {
		List<Bid> result = new ArrayList<>();
		totals.forEach((player, total) -> {
			if (leader == null || !player.equals(leader.player())) result.add(new Bid(player, total));
		});
		result.sort((a, b) -> b.total().compareTo(a.total()));
		return result;
	}

	public String timeLeft(long now) {
		long seconds = Math.max(0, (end - now + 999) / 1000);
		return String.format("%d:%02d", seconds / 60, seconds % 60);
	}

	/** "$1.5M" */
	public static String money(BigDecimal amount) {
		return IncomeParser.format(amount).substring(1);
	}
}
