package com.slayercompanion.inventory;

import java.util.List;
import lombok.Value;

/** A suggested 28-slot inventory: lines in the order to withdraw them, food last to fill what's left. */
@Value
public class InventoryPlan
{
	public static final int SLOTS = 28;

	@Value
	public static class Line
	{
		/** "Camelot Teleport runes", "4 × Prayer potion". */
		String label;
		/** Item to picture. */
		int itemId;
		/** Inventory slots it takes (stackables take 1). */
		int slots;
		/** The player owns it (enough of it, for food). */
		boolean have;
		/** Why it's here: "Lands 40 tiles from the spot", "~3 doses for 25 min". */
		String reason;
	}

	List<Line> lines;

	public int getSlotsUsed()
	{
		return lines.stream().mapToInt(Line::getSlots).sum();
	}

	/** "26 of 28 slots". */
	public String getSlotsText()
	{
		return getSlotsUsed() + " of " + SLOTS + " slots";
	}
}
