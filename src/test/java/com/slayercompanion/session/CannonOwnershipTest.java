package com.slayercompanion.session;

import com.slayercompanion.session.CannonOwnership.Source;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class CannonOwnershipTest
{
	private static final IntUnaryOperator NONE = id -> 0;

	private static IntUnaryOperator items(int... ids)
	{
		Map<Integer, Integer> m = new HashMap<>();
		for (int id : ids)
		{
			m.merge(id, 1, Integer::sum);
		}
		return id -> m.getOrDefault(id, 0);
	}

	private static final int[] PLAIN = {ItemID.CANNON_BASE, ItemID.CANNON_STAND, ItemID.CANNON_BARRELS,
		ItemID.CANNON_FURNACE};

	@Test
	public void itemIdsMatchRuneLite()
	{
		assertEquals(6, ItemID.CANNON_BASE);
		assertEquals(8, ItemID.CANNON_STAND);
		assertEquals(10, ItemID.CANNON_BARRELS);
		assertEquals(12, ItemID.CANNON_FURNACE);
		assertEquals(26520, ItemID.CANNON_BASE_OR);
		assertEquals(12863, ItemID.DWARF_CANNON_SET);
	}

	@Test
	public void allFourPartsInBank()
	{
		assertEquals(Source.BANK, CannonOwnership.find(items(PLAIN), NONE, false));
	}

	@Test
	public void allFourPartsCarried()
	{
		assertEquals(Source.CARRIED, CannonOwnership.find(NONE, items(PLAIN), false));
	}

	@Test
	public void partsSplitBetweenBankAndInventory()
	{
		IntUnaryOperator bank = items(ItemID.CANNON_BASE, ItemID.CANNON_STAND);
		IntUnaryOperator inv = items(ItemID.CANNON_BARRELS, ItemID.CANNON_FURNACE);
		assertEquals(Source.BANK_AND_CARRIED, CannonOwnership.find(bank, inv, false));
	}

	@Test
	public void missingPartIsNotOwned()
	{
		IntUnaryOperator bank = items(ItemID.CANNON_BASE, ItemID.CANNON_STAND, ItemID.CANNON_BARRELS);
		assertEquals(Source.NONE, CannonOwnership.find(bank, NONE, false));
		assertFalse(Source.NONE.owned());
	}

	@Test
	public void ornamentPartsMixWithPlain()
	{
		IntUnaryOperator bank = items(ItemID.CANNON_BASE_OR, ItemID.CANNON_STAND, ItemID.CANNON_BARRELS_OR,
			ItemID.CANNON_FURNACE_OR);
		assertEquals(Source.BANK, CannonOwnership.find(bank, NONE, false));
	}

	@Test
	public void cannonSetCounts()
	{
		assertEquals(Source.BANK, CannonOwnership.find(items(ItemID.DWARF_CANNON_SET), NONE, false));
	}

	@Test
	public void placedCannonIsOwnedWithNoParts()
	{
		assertEquals(Source.PLACED, CannonOwnership.find(NONE, NONE, true));
		assertTrue(Source.PLACED.owned());
	}

	@Test
	public void parseRoundTripsAndDefaultsToNone()
	{
		for (Source s : Source.values())
		{
			assertEquals(s, CannonOwnership.parse(s.name()));
		}
		assertEquals(Source.NONE, CannonOwnership.parse(null));
		assertEquals(Source.NONE, CannonOwnership.parse("junk"));
	}
}
