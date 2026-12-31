package de.donutprofit;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class ItemIcons {
	/** The icon for an item id like "minecraft:elytra"; empty if the id is unknown. */
	public static ItemStack stack(String id) {
		Identifier key = id.isEmpty() ? null : Identifier.tryParse(id);
		return key == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(key));
	}
}
