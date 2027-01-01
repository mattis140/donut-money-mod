package de.donutprofit;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the box with the left mouse button, press ESC to save. */
public class MoveScreen extends Screen {
	private boolean dragging;
	private double offsetX;
	private double offsetY;

	public MoveScreen() {
		super(Component.literal("Move Donut Profit"));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		// no blur or dimming, so you can see where the box goes
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, "Drag the box. Press ESC to save.", width / 2, 10, 0xFFFFFFFF);
		ProfitHud.draw(graphics, DonutProfitClient.config.x, DonutProfitClient.config.y);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		Config config = DonutProfitClient.config;
		if (event.button() == 0
				&& event.x() >= config.x && event.x() <= config.x + ProfitHud.width()
				&& event.y() >= config.y && event.y() <= config.y + ProfitHud.height()) {
			dragging = true;
			offsetX = event.x() - config.x;
			offsetY = event.y() - config.y;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (!dragging) return super.mouseDragged(event, dragX, dragY);
		Config config = DonutProfitClient.config;
		config.x = Math.max(0, Math.min((int) (event.x() - offsetX), width - ProfitHud.width()));
		config.y = Math.max(0, Math.min((int) (event.y() - offsetY), height - ProfitHud.height()));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		return super.mouseReleased(event);
	}

	@Override
	public void removed() {
		DonutProfitClient.config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
