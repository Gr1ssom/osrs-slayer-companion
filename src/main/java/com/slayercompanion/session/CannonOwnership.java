package com.slayercompanion.session;

import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.runelite.api.ItemID;

/**
 * Whether the player owns a dwarf multicannon: all four parts (base, stand, barrels, furnace) across bank and
 * carried items, a dwarf cannon set, or the cannon set up right now. Each part may be the plain or the
 * ornament-kit ("or") version. Plain Java so it is unit-testable.
 */
public final class CannonOwnership
{
	public static final Set<Integer> BASE_IDS = Set.of(ItemID.CANNON_BASE, ItemID.CANNON_BASE_OR);
	public static final Set<Integer> STAND_IDS = Set.of(ItemID.CANNON_STAND, ItemID.CANNON_STAND_OR);
	public static final Set<Integer> BARRELS_IDS = Set.of(ItemID.CANNON_BARRELS, ItemID.CANNON_BARRELS_OR);
	public static final Set<Integer> FURNACE_IDS = Set.of(ItemID.CANNON_FURNACE, ItemID.CANNON_FURNACE_OR);
	/** The Grand Exchange item set: all four parts in one item. */
	public static final Set<Integer> SET_IDS = Set.of(ItemID.DWARF_CANNON_SET);
	public static final List<Set<Integer>> PARTS = List.of(BASE_IDS, STAND_IDS, BARRELS_IDS, FURNACE_IDS);

	/** Where the cannon was found, most specific first. */
	public enum Source
	{
		/** The cannon is set up in the world. */
		PLACED,
		/** All parts in the bank. */
		BANK,
		/** All parts carried (inventory or worn). */
		CARRIED,
		/** Some parts in the bank, the rest carried. */
		BANK_AND_CARRIED,
		NONE;

		public boolean owned()
		{
			return this != NONE;
		}
	}

	private CannonOwnership()
	{
	}

	/**
	 * @param bank    item id to quantity in the bank (0 when absent)
	 * @param carried item id to quantity in inventory and worn (0 when absent)
	 * @param placed  cannon set up ({@link CannonRunway#isPlaced})
	 */
	public static Source find(IntUnaryOperator bank, IntUnaryOperator carried, boolean placed)
	{
		if (placed)
		{
			return Source.PLACED;
		}
		if (complete(bank))
		{
			return Source.BANK;
		}
		if (complete(carried))
		{
			return Source.CARRIED;
		}
		return complete(id -> bank.applyAsInt(id) + carried.applyAsInt(id)) ? Source.BANK_AND_CARRIED : Source.NONE;
	}

	private static boolean complete(IntUnaryOperator count)
	{
		if (any(SET_IDS, count))
		{
			return true;
		}
		for (Set<Integer> part : PARTS)
		{
			if (!any(part, count))
			{
				return false;
			}
		}
		return true;
	}

	private static boolean any(Set<Integer> ids, IntUnaryOperator count)
	{
		for (int id : ids)
		{
			if (count.applyAsInt(id) > 0)
			{
				return true;
			}
		}
		return false;
	}

	/** Parses a saved {@link Source} name; {@link Source#NONE} for null or unknown. */
	public static Source parse(String saved)
	{
		if (saved != null)
		{
			for (Source s : Source.values())
			{
				if (s.name().equals(saved))
				{
					return s;
				}
			}
		}
		return Source.NONE;
	}
}
