package com.slayercompanion.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.runelite.api.ItemID;
import org.junit.Test;

public class FoodItemsTest
{
	private static Optional<FoodItems.Food> pick(boolean wilderness, int... idCountPairs)
	{
		Map<Integer, Integer> bank = new HashMap<>();
		for (int i = 0; i < idCountPairs.length; i += 2)
		{
			bank.put(idCountPairs[i], idCountPairs[i + 1]);
		}
		return FoodItems.pick(id -> bank.getOrDefault(id, 0), wilderness);
	}

	@Test
	public void foodsAreListedBestHealingFirst()
	{
		FoodItems.Food[] all = FoodItems.Food.values();
		for (int i = 1; i < all.length; i++)
		{
			assertTrue(all[i - 1] + " before " + all[i], all[i - 1].getHeal() >= all[i].getHeal());
		}
		assertEquals(20, FoodItems.Food.SHARK.getHeal());
		assertEquals(12, FoodItems.Food.LOBSTER.getHeal());
		assertEquals(9, FoodItems.Food.SALMON.getHeal());
	}

	@Test
	public void bestFoodWithATripsWorthBeatsABiggerStackOfWorseFood()
	{
		assertEquals(Optional.of(FoodItems.Food.SHARK), pick(false, ItemID.SALMON, 5000, ItemID.SHARK, 400));
	}

	@Test
	public void tripThresholdIsInclusive()
	{
		assertEquals(Optional.of(FoodItems.Food.TUNA), pick(false, ItemID.TUNA, FoodItems.TRIP_SUPPLY,
			ItemID.SHARK, FoodItems.TRIP_SUPPLY - 1));
	}

	@Test
	public void fallsBackToBestOwnedWhenNothingHasATripsWorth()
	{
		assertEquals(Optional.of(FoodItems.Food.SHARK), pick(false, ItemID.SHARK, 5, ItemID.TROUT, 19));
		assertEquals(Optional.empty(), pick(false));
	}

	@Test
	public void blightedFoodIgnoredOutsideTheWildernessPickedInside()
	{
		int[] bank = {ItemID.BLIGHTED_ANGLERFISH, 200, ItemID.SHARK, 100};
		assertEquals(Optional.of(FoodItems.Food.SHARK), pick(false, bank));
		assertEquals(Optional.of(FoodItems.Food.BLIGHTED_ANGLERFISH), pick(true, bank));
		assertEquals(Optional.empty(), pick(false, ItemID.BLIGHTED_KARAMBWAN, 50));
		assertFalse(FoodItems.Food.BLIGHTED_MANTA_RAY.usableIn(false));
	}

	@Test
	public void blightedFoodStillCountsAsFoodWhenEaten()
	{
		assertTrue(FoodItems.isFood(ItemID.BLIGHTED_MANTA_RAY));
		assertEquals(24589, ItemID.BLIGHTED_MANTA_RAY);
		assertEquals(24592, ItemID.BLIGHTED_ANGLERFISH);
		assertEquals(24595, ItemID.BLIGHTED_KARAMBWAN);
	}
}
