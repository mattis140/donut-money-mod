package de.donutprofit;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** A searchable grid of all items. ESC goes back without choosing. */
public class ItemPickerScreen extends Screen {
	private static final int CELL = 20;
	private static final int TOP = 48;

	private final Screen parent;
	/** receives item id and display name */
	private final BiConsumer<String, String> onPick;
	private final List<Item> matches = new ArrayList<>();
	private String search = "";
	private int scroll;

	public ItemPickerScreen(Screen parent, BiConsumer<String, String> onPick) {
		super(Component.literal("Choose an item"));
		this.parent = parent;
		this.onPick = onPick;
	}

	@Override
	protected void init() {
		EditBox box = new EditBox(font, width / 2 - 90, 22, 180, 18, Component.literal("Search"));
		box.setValue(search);
		box.setResponder(value -> {
			search = value;
			scroll = 0;
			filter();
		});
		addRenderableWidget(box);
		setInitialFocus(box);
		filter();
	}

	private void filter() {
		String query = search.trim().toLowerCase(Locale.ROOT);
		matches.clear();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) continue;
			String name = new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
			if (name.contains(query) || BuiltInRegistries.ITEM.getKey(item).getPath().contains(query)) {
				matches.add(item);
			}
		}
	}

	private int columns() {
		return Math.max(1, Math.min(14, (width - 20) / CELL));
	}

	private int rows() {
		return Math.max(1, (height - TOP - 24) / CELL);
	}

	/** Index in matches under the mouse, or -1. */
	private int indexAt(double mouseX, double mouseY) {
		int column = (int) Math.floor((mouseX - (width - columns() * CELL) / 2) / CELL);
		int row = (int) Math.floor((mouseY - TOP) / CELL);
		if (column < 0 || column >= columns() || row < 0 || row >= rows()) return -1;
		int index = (scroll + row) * columns() + column;
		return index < matches.size() ? index : -1;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
		int maxScroll = Math.max(0, (matches.size() + columns() - 1) / columns() - rows());
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		int left = (width - columns() * CELL) / 2;
		int hovered = indexAt(mouseX, mouseY);

		for (int i = scroll * columns(); i < Math.min(matches.size(), (scroll + rows()) * columns()); i++) {
			int x = left + i % columns() * CELL;
			int y = TOP + (i / columns() - scroll) * CELL;
			graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, i == hovered ? Theme.current().accent() : Theme.current().button());
			graphics.item(new ItemStack(matches.get(i)), x + 2, y + 2);
		}

		String name = hovered >= 0 ? new ItemStack(matches.get(hovered)).getHoverName().getString()
				: matches.isEmpty() ? "No item found" : "";
		graphics.centeredText(font, name, width / 2, height - 16, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int index = event.button() == 0 ? indexAt(event.x(), event.y()) : -1;
		if (index < 0) return super.mouseClicked(event, doubleClick);
		Item item = matches.get(index);
		onPick.accept(BuiltInRegistries.ITEM.getKey(item).toString(), new ItemStack(item).getHoverName().getString());
		onClose();
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 2); // upper limit set in render
		return true;
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
