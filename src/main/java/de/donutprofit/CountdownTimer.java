package de.donutprofit;

/** A named countdown. It is not saved. */
public record CountdownTimer(String name, long end) {
	public static CountdownTimer start(String name, int minutes, long now) {
		String label = name.isBlank() ? "Timer" : name.trim();
		return new CountdownTimer(label, now + minutes * 60_000L);
	}

	public boolean running(long now) {
		return now < end;
	}

	/** "Farm: 4:59" */
	public String line(long now) {
		long seconds = Math.max(0, (end - now + 999) / 1000);
		return String.format("%s: %d:%02d", name, seconds / 60, seconds % 60);
	}
}
