package com.slayercompanion.session;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import lombok.Getter;
import net.runelite.api.ItemID;

/** Common foods: used to estimate food consumption per kill and to pick the food to bring. */
public final class FoodItems
{
	/** A trip's worth of food: a food is worth bringing when the player owns at least this many. */
	public static final int TRIP_SUPPLY = 20;

	/**
	 * Known foods, best healing first; ties keep this order. Heal is hitpoints restored per bite (OSRS Wiki), so
	 * multi-bite food (pizza, cake) ranks by one eat, not the whole item. Anglerfish scales with Hitpoints level;
	 * 22 is its heal at 92+ Hitpoints.
	 */
	@Getter
	public enum Food
	{
		ANGLERFISH(ItemID.ANGLERFISH, "Anglerfish", 22, false),
		BLIGHTED_ANGLERFISH(ItemID.BLIGHTED_ANGLERFISH, "Blighted anglerfish", 22, true),
		MANTA_RAY(ItemID.MANTA_RAY, "Manta ray", 22, false),
		BLIGHTED_MANTA_RAY(ItemID.BLIGHTED_MANTA_RAY, "Blighted manta ray", 22, true),
		DARK_CRAB(ItemID.DARK_CRAB, "Dark crab", 22, false),
		SHARK(ItemID.SHARK, "Shark", 20, false),
		KARAMBWAN(ItemID.COOKED_KARAMBWAN, "Karambwan", 18, false),
		BLIGHTED_KARAMBWAN(ItemID.BLIGHTED_KARAMBWAN, "Blighted karambwan", 18, true),
		MONKFISH(ItemID.MONKFISH, "Monkfish", 16, false),
		POTATO_WITH_CHEESE(ItemID.POTATO_WITH_CHEESE, "Potato with cheese", 16, false),
		SWORDFISH(ItemID.SWORDFISH, "Swordfish", 14, false),
		LOBSTER(ItemID.LOBSTER, "Lobster", 12, false),
		PINEAPPLE_PIZZA(ItemID.PINEAPPLE_PIZZA, "Pineapple pizza", 11, false),
		HALF_PINEAPPLE_PIZZA(ItemID._12_PINEAPPLE_PIZZA, "1/2 pineapple pizza", 11, false),
		TUNA(ItemID.TUNA, "Tuna", 10, false),
		SALMON(ItemID.SALMON, "Salmon", 9, false),
		TROUT(ItemID.TROUT, "Trout", 7, false),
		CAKE(ItemID.CAKE, "Cake", 4, false),
		TWO_THIRDS_CAKE(ItemID._23_CAKE, "2/3 cake", 4, false),
		SLICE_OF_CAKE(ItemID.SLICE_OF_CAKE, "Slice of cake", 4, false);

		private final int itemId;
		private final String displayName;
		private final int heal;
		/** Blighted food can only be eaten in the Wilderness. */
		private final boolean blighted;

		Food(int itemId, String displayName, int heal, boolean blighted)
		{
			this.itemId = itemId;
			this.displayName = displayName;
			this.heal = heal;
			this.blighted = blighted;
		}

		/** Blighted food only counts in the Wilderness. */
		public boolean usableIn(boolean wilderness)
		{
			return wilderness || !blighted;
		}
	}

	private static final Set<Integer> FOOD;

	static
	{
		Set<Integer> ids = new LinkedHashSet<>();
		for (Food f : Food.values())
		{
			ids.add(f.getItemId());
		}
		FOOD = Collections.unmodifiableSet(ids);
	}

	private FoodItems()
	{
	}

	/** All food item ids this plugin knows, best healing first (blighted food included). */
	public static Set<Integer> ids()
	{
		return FOOD;
	}

	/** Any known food, blighted included: what is actually carried and eaten. */
	public static boolean isFood(int itemId)
	{
		return FOOD.contains(itemId);
	}

	/**
	 * The food to bring: the best-healing one owned at least {@link #TRIP_SUPPLY} times, else the best-healing one
	 * owned at all. Blighted food is ignored unless the location is in the Wilderness.
	 *
	 * @param count how many of an item id the player owns
	 * @return empty when no usable food is owned
	 */
	public static Optional<Food> pick(IntUnaryOperator count, boolean wilderness)
	{
		Food fallback = null;
		for (Food f : Food.values())
		{
			if (!f.usableIn(wilderness))
			{
				continue;
			}
			int n = count.applyAsInt(f.getItemId());
			if (n >= TRIP_SUPPLY)
			{
				// Values are best-first, so the first one with a trip's worth heals the most.
				return Optional.of(f);
			}
			if (n > 0 && fallback == null)
			{
				fallback = f;
			}
		}
		return Optional.ofNullable(fallback);
	}
}
