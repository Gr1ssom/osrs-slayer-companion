package com.slayercompanion.locations;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.slayercompanion.data.Drop;
import com.slayercompanion.data.Location;
import com.slayercompanion.data.Monster;
import java.util.function.IntPredicate;
import java.util.function.IntToLongFunction;
import org.junit.Test;

public class EstimatesTest
{
	@Test
	public void killsPerHourFormula()
	{
		Monster m = new Monster();
		m.setHitpoints(111);
		Location l = new Location();
		l.setOverheadSeconds(4);
		l.setKillSpeedFactor(1.0);
		assertEquals(150, Estimates.killsPerHour(5.55, m, l), 0.01);
	}

	@Test
	public void killSpeedFactorScales()
	{
		Monster m = new Monster();
		m.setHitpoints(100);
		Location l = new Location();
		l.setOverheadSeconds(0);
		l.setKillSpeedFactor(2.0);
		assertEquals(3600 / 20.0 * 2, Estimates.killsPerHour(5, m, l), 0.01);
	}

	@Test
	public void fewSpawnsLowersXpPerHour()
	{
		Monster m = new Monster();
		m.setHitpoints(100);
		m.setSlayerXp(100);
		Location plain = new Location();
		plain.setOverheadSeconds(4);
		plain.setKillSpeedFactor(1.0);
		Location few = new Location();
		few.setOverheadSeconds(4);
		few.setKillSpeedFactor(1.0);
		few.getTags().add(Location.FEW_SPAWNS_TAG);

		double plainXp = Estimates.xpPerHour(Estimates.killsPerHour(5, m, plain), m);
		double fewXp = Estimates.xpPerHour(Estimates.killsPerHour(5, m, few), m);
		assertTrue(fewXp < plainXp);
		assertEquals(plainXp * Estimates.FEW_SPAWNS_FACTOR, fewXp, 0.01);
	}

	@Test
	public void fewSpawnsDropsTheMultiCannonBonusInsteadOfStacking()
	{
		Monster m = new Monster();
		m.setHitpoints(100);
		Location few = new Location();
		few.setOverheadSeconds(0);
		few.setKillSpeedFactor(1.4);
		few.getTags().add(Location.FEW_SPAWNS_TAG);
		assertEquals(3600 / 20.0 * Estimates.FEW_SPAWNS_FACTOR, Estimates.killsPerHour(5, m, few), 0.01);

		// A slow spot (factor below 1) keeps its own slowdown on top.
		few.setKillSpeedFactor(0.8);
		assertEquals(3600 / 20.0 * 0.8 * Estimates.FEW_SPAWNS_FACTOR, Estimates.killsPerHour(5, m, few), 0.01);
	}

	@Test
	public void xpPerHour()
	{
		Monster m = new Monster();
		m.setSlayerXp(50);
		assertEquals(5000, Estimates.xpPerHour(100, m), 0.001);
	}

	@Test
	public void gpPerKillUsesAverageQuantity()
	{
		Monster m = new Monster();
		Drop d = new Drop();
		d.setItemId(1);
		d.setRate(0.5);
		d.setQtyMin(2);
		d.setQtyMax(4);
		m.getDrops().add(d);
		assertEquals(0.5 * 3 * 10, Estimates.gpPerKill(m, id -> 10, id -> true), 0.001);
	}

	private static Drop drop(int itemId)
	{
		Drop d = new Drop();
		d.setItemId(itemId);
		d.setRate(1);
		d.setQtyMin(1);
		d.setQtyMax(1);
		return d;
	}

	/** Mirrors the plugin's rule: stackables always count, others only at or above the minimum value. */
	private static double gpPerKillWithRule(Monster m, long minValue)
	{
		// 1 = bronze dagger (40 gp, not stackable), 2 = coins stack (40 gp, stackable),
		// 3 = rune longsword (18,000 gp, not stackable).
		IntToLongFunction price = id -> id == 3 ? 18_000 : 40;
		IntPredicate stackable = id -> id == 2;
		return Estimates.gpPerKill(m, price, id -> stackable.test(id) || price.applyAsLong(id) >= minValue);
	}

	@Test
	public void cheapNonStackableDropIsLeftOut()
	{
		Monster m = new Monster();
		m.getDrops().add(drop(1));
		assertEquals(0, gpPerKillWithRule(m, 1000), 0.001);
	}

	@Test
	public void cheapStackableDropStillCounts()
	{
		Monster m = new Monster();
		m.getDrops().add(drop(2));
		assertEquals(40, gpPerKillWithRule(m, 1000), 0.001);
	}

	@Test
	public void valuableNonStackableDropCounts()
	{
		Monster m = new Monster();
		m.getDrops().add(drop(3));
		assertEquals(18_000, gpPerKillWithRule(m, 1000), 0.001);
	}

	@Test
	public void mixedTableCountsOnlyWhatGetsPickedUp()
	{
		Monster m = new Monster();
		m.getDrops().add(drop(1));
		m.getDrops().add(drop(2));
		m.getDrops().add(drop(3));
		assertEquals(18_040, gpPerKillWithRule(m, 1000), 0.001);
		// A minimum of 0 counts everything, as before.
		assertEquals(18_080, gpPerKillWithRule(m, 0), 0.001);
	}

	@Test
	public void gpPerHourAddsBonus()
	{
		Location l = new Location();
		l.setBonusGpPerKill(100);
		assertEquals(10 * 300, Estimates.gpPerHour(10, 200, l), 0.001);
	}

	private static Location cannonSpot(double plain, double cannon, double balls)
	{
		Location l = new Location();
		l.setOverheadSeconds(0);
		l.setKillSpeedFactor(plain);
		l.setCannonSpeedFactor(cannon);
		l.setCannonballsPerHour(balls);
		l.getTags().add(Location.CANNON_TAG);
		l.getTags().add("Multi-combat");
		return l;
	}

	private static Location singleCannonSpot(double plain, double cannon, double balls)
	{
		Location l = cannonSpot(plain, cannon, balls);
		l.getTags().remove("Multi-combat");
		l.getTags().add("Single-combat");
		return l;
	}

	@Test
	public void cannonSpeedReplacesKillSpeedFactor()
	{
		Monster m = new Monster();
		m.setHitpoints(100);
		Location l = cannonSpot(1.2, 2.0, 1000);
		assertEquals(3600 / 20.0 * 1.2, Estimates.killsPerHour(5, m, l, false), 0.01);
		// Replaces, not multiplies: 2.0, not 1.2 * 2.0.
		assertEquals(3600 / 20.0 * 2.0, Estimates.killsPerHour(5, m, l, true), 0.01);
	}

	@Test
	public void cannonIgnoredWhereNotAllowed()
	{
		Monster m = new Monster();
		m.setHitpoints(100);
		Location noTag = cannonSpot(1.2, 2.0, 1000);
		noTag.getTags().clear();
		Location noFactor = cannonSpot(1.2, 0, 0);
		assertEquals(3600 / 20.0 * 1.2, Estimates.killsPerHour(5, m, noTag, true), 0.01);
		assertEquals(3600 / 20.0 * 1.2, Estimates.killsPerHour(5, m, noFactor, true), 0.01);
		assertEquals(0, Estimates.cannonballCostPerHour(noTag, true, 200), 0.001);
	}

	@Test
	public void fewSpawnsMultiCombatWithCannonOnlyGetsTheSmallSlowdown()
	{
		// Charred Dungeon hellhounds: 5 spawns, multi-combat. All of them stack on you and the cannon hits
		// every one, so the group dies together.
		Monster m = new Monster();
		m.setHitpoints(100);
		Location l = cannonSpot(1.0, 1.5, 600);
		l.getTags().add(Location.FEW_SPAWNS_TAG);
		assertEquals(3600 / 20.0 * 1.5 * Estimates.FEW_SPAWNS_CANNON_MULTI_FACTOR, Estimates.killsPerHour(5, m, l, true), 0.01);
		assertEquals(3600 / 20.0 * Estimates.FEW_SPAWNS_FACTOR, Estimates.killsPerHour(5, m, l, false), 0.01);
	}

	@Test
	public void fewSpawnsSingleCombatKeepsTheFullSlowdownWithACannon()
	{
		Monster m = new Monster();
		m.setHitpoints(100);
		Location l = singleCannonSpot(1.0, 1.1, 300);
		l.getTags().add(Location.FEW_SPAWNS_TAG);
		assertEquals(3600 / 20.0 * Estimates.FEW_SPAWNS_FACTOR, Estimates.killsPerHour(5, m, l, true), 0.01);
		assertEquals(3600 / 20.0 * Estimates.FEW_SPAWNS_FACTOR, Estimates.killsPerHour(5, m, l, true, true), 0.01);
	}

	@Test
	public void singleCombatCannonOnlyHitsYourTargetUnlessSafespotting()
	{
		// Stronghold Slayer Cave hellhounds: single-combat, 13 spawns, data says 1.3 with a cannon.
		Monster m = new Monster();
		m.setHitpoints(100);
		Location l = singleCannonSpot(1.0, 1.3, 600);
		assertEquals(3600 / 20.0 * Estimates.SINGLE_COMBAT_CANNON_CAP, Estimates.killsPerHour(5, m, l, true, false), 0.01);
		// Safespotting: nothing attacks you, so the cannon fires at every hellhound in range.
		assertEquals(3600 / 20.0 * 1.6, Estimates.killsPerHour(5, m, l, true, true), 0.01);
	}

	@Test
	public void charredDungeonBeatsStrongholdForMeleeWithACannon()
	{
		Monster m = new Monster();
		m.setHitpoints(100);
		Location charred = cannonSpot(1.0, 1.5, 600);
		charred.getTags().add(Location.FEW_SPAWNS_TAG);
		Location stronghold = singleCannonSpot(1.0, 1.3, 600);
		assertTrue(Estimates.killsPerHour(5, m, charred, true, false) > Estimates.killsPerHour(5, m, stronghold, true, false));
	}

	@Test
	public void profitSubtractsCannonballs()
	{
		Location l = cannonSpot(1.2, 2.0, 1000);
		assertEquals(1000 * 210, Estimates.cannonballCostPerHour(l, true, 210), 0.001);
		assertEquals(500_000 - 210_000, Estimates.profitPerHour(500_000, l, true, 210), 0.001);
		// No cannon: nothing to buy.
		assertEquals(0, Estimates.cannonballCostPerHour(l, false, 210), 0.001);
		assertEquals(500_000, Estimates.profitPerHour(500_000, l, false, 210), 0.001);
	}
}
