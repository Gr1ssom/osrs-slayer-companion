package com.slayercompanion.locations;

import com.slayercompanion.data.Drop;
import com.slayercompanion.data.Location;
import com.slayercompanion.data.Monster;
import java.util.function.IntPredicate;
import java.util.function.IntToLongFunction;

public final class Estimates
{
	/**
	 * Kill-rate multiplier for "Few spawns" locations (5 or fewer spawns of the task monster).
	 * With that few monsters and typical respawn timers, a fast killer clears the area and then
	 * idles for a large share of the trip; 0.6 (about 40% of the time waiting) is a deliberately
	 * rough middle ground between "barely matters" and "half the trip spent waiting".
	 */
	public static final double FEW_SPAWNS_FACTOR = 0.6;

	/**
	 * Few-spawns slowdown for a multi-combat spot with a cannon. Every monster attacks at once and the
	 * cannon hits them all, so they die together and the wait for respawns is short: about 10% of the trip.
	 */
	public static final double FEW_SPAWNS_CANNON_MULTI_FACTOR = 0.9;

	/**
	 * Most a cannon helps in single combat while a monster is attacking you: it only shoots that monster
	 * (wiki, Dwarf multicannon), adding a little damage to your current kill.
	 */
	public static final double SINGLE_COMBAT_CANNON_CAP = 1.1;

	/**
	 * Safespotting in single combat, nothing attacks you, so the cannon fires at every monster in range as
	 * in multi combat. The data's single-combat cannon factors (1.2-1.4) are doubled in their bonus, which
	 * lands them on the multi-combat figures for the same spawn counts (1.4-1.8).
	 */
	public static final double SINGLE_SAFESPOT_CANNON_BONUS_SCALE = 2.0;

	private Estimates()
	{
	}

	public static double killsPerHour(double dps, Monster monster, Location location)
	{
		return killsPerHour(dps, monster, location, false);
	}

	/** @param cannon the player is using a cannon; only counts where {@link Location#isCannonAllowed()} */
	public static double killsPerHour(double dps, Monster monster, Location location, boolean cannon)
	{
		return killsPerHour(dps, monster, location, cannon, false);
	}

	/**
	 * @param cannon       the player is using a cannon; only counts where {@link Location#isCannonAllowed()}
	 * @param safespotting the player ranges or mages from a safespot, so nothing attacks them
	 */
	public static double killsPerHour(double dps, Monster monster, Location location, boolean cannon,
		boolean safespotting)
	{
		if (dps <= 0)
		{
			return 0;
		}
		double secondsPerKill = monster.getHitpoints() / dps + location.getOverheadSeconds();
		return 3600 / secondsPerKill * speedFactor(location, cannon, safespotting);
	}

	/** Whether a cannon actually changes anything here: the player wants one and the spot allows it. */
	public static boolean usesCannon(Location location, boolean cannon)
	{
		return cannon && location.isCannonAllowed();
	}

	static double speedFactor(Location location)
	{
		return speedFactor(location, false);
	}

	static double speedFactor(Location location, boolean cannon)
	{
		return speedFactor(location, cannon, false);
	}

	/**
	 * Kill-speed multiplier for the spot. Without a cannon: killSpeedFactor, and at a few-spawns spot any
	 * crowd bonus is dropped before the respawn slowdown (no crowd to stack).
	 * With a cannon, how much it helps depends on who it can shoot:
	 * <ul>
	 * <li>Multi-combat: cannonSpeedFactor; at a few-spawns spot only the small
	 * {@link #FEW_SPAWNS_CANNON_MULTI_FACTOR} slowdown, since the cannon kills the whole group together.</li>
	 * <li>Single-combat while safespotting: the cannon shoots every monster in range, so its bonus is
	 * scaled up to the multi-combat level ({@link #SINGLE_SAFESPOT_CANNON_BONUS_SCALE}).</li>
	 * <li>Single-combat otherwise: it only shoots the monster attacking you, at most
	 * {@link #SINGLE_COMBAT_CANNON_CAP}.</li>
	 * </ul>
	 * Single-combat few-spawns spots keep the full slowdown either way. A cannon never makes a spot slower
	 * than going without one.
	 */
	static double speedFactor(Location location, boolean cannon, boolean safespotting)
	{
		double plain = location.getKillSpeedFactor();
		if (location.isFewSpawns())
		{
			plain = Math.min(plain, 1.0) * FEW_SPAWNS_FACTOR;
		}
		if (!usesCannon(location, cannon))
		{
			return plain;
		}

		double factor = location.getCannonSpeedFactor();
		if (location.isMultiCombat())
		{
			if (location.isFewSpawns())
			{
				factor *= FEW_SPAWNS_CANNON_MULTI_FACTOR;
			}
		}
		else
		{
			factor = safespotting
				? 1 + (factor - 1) * SINGLE_SAFESPOT_CANNON_BONUS_SCALE
				: Math.min(factor, SINGLE_COMBAT_CANNON_CAP);
			if (location.isFewSpawns())
			{
				factor = Math.min(factor, 1.0) * FEW_SPAWNS_FACTOR;
			}
		}
		return Math.max(factor, plain);
	}

	public static double xpPerHour(double killsPerHour, Monster monster)
	{
		return killsPerHour * monster.getSlayerXp();
	}

	/**
	 * Expected GP per kill from the drop table, counting only drops the player would pick up.
	 * worthPickingUp decides by item id (the plugin accepts stackables, and non-stackables worth at
	 * least the "Minimum loot value" setting).
	 */
	public static double gpPerKill(Monster monster, IntToLongFunction price, IntPredicate worthPickingUp)
	{
		double total = 0;
		for (Drop d : monster.getDrops())
		{
			if (!worthPickingUp.test(d.getItemId()))
			{
				continue;
			}
			total += d.getRate() * (d.getQtyMin() + d.getQtyMax()) / 2.0 * price.applyAsLong(d.getItemId());
		}
		return total;
	}

	public static double gpPerHour(double killsPerHour, double gpPerKill, Location location)
	{
		return killsPerHour * (gpPerKill + location.getBonusGpPerKill());
	}

	/** GP spent on steel cannonballs per hour at this spot; 0 when not cannoning here. */
	public static double cannonballCostPerHour(Location location, boolean cannon, double cannonballPrice)
	{
		return usesCannon(location, cannon) ? location.getCannonballsPerHour() * Math.max(0, cannonballPrice) : 0;
	}

	/** Loot GP/hr minus cannonballs fired (when cannoning here). */
	public static double profitPerHour(double gpPerHour, Location location, boolean cannon, double cannonballPrice)
	{
		return gpPerHour - cannonballCostPerHour(location, cannon, cannonballPrice);
	}
}
