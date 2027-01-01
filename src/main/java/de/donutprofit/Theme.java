package de.donutprofit;

/** Menu and HUD colors. Profit stays green and loss red in every theme. */
public record Theme(String name, int accent, int panel, int bar, int row, int button) {
	private static final Theme[] ALL = {
			new Theme("Classic", 0xFF66FFCC, 0xFF16181D, 0xFF262A33, 0xFF20242C, 0xFF3A3F4A),
			new Theme("Donut", 0xFFFF8AC4, 0xFF1D161B, 0xFF33262F, 0xFF2C2029, 0xFF4A3A45),
			new Theme("Gold", 0xFFFFC93C, 0xFF1B1812, 0xFF302A1C, 0xFF28241A, 0xFF4A422E),
			new Theme("Purple", 0xFFB79CFF, 0xFF18161F, 0xFF2B2638, 0xFF23202E, 0xFF423B55),
			new Theme("Mono", 0xFFE0E0E0, 0xFF161616, 0xFF2A2A2A, 0xFF222222, 0xFF444444)
	};

	public static Theme current() {
		return ALL[Math.floorMod(DonutProfitClient.config.theme, ALL.length)];
	}
}
