package com.slayercompanion.locations;

import com.slayercompanion.data.Drop;
import com.slayercompanion.data.Location;
import com.slayercompanion.data.Monster;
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

	private Estimates()
	{
	}

	public static double killsPerHour(double dps, Monster monster, Location location)
	{
		if (dps <= 0)
		{
			return 0;
		}
		double secondsPerKill = monster.getHitpoints() / dps + location.getOverheadSeconds();
		return 3600 / secondsPerKill * speedFactor(location);
	}

	/**
	 * The location's killSpeedFactor, with the few-spawns slowdown applied. Above 1.0 that factor is
	 * the multi-combat / cannon bonus, which assumes a crowd to stack; a few-spawns spot has no crowd,
	 * so the bonus is dropped before the slowdown rather than the two partly cancelling out.
	 */
	static double speedFactor(Location location)
	{
		double factor = location.getKillSpeedFactor();
		if (location.isFewSpawns())
		{
			factor = Math.min(factor, 1.0) * FEW_SPAWNS_FACTOR;
		}
		return factor;
	}

	public static double xpPerHour(double killsPerHour, Monster monster)
	{
		return killsPerHour * monster.getSlayerXp();
	}

	public static double gpPerKill(Monster monster, IntToLongFunction price)
	{
		double total = 0;
		for (Drop d : monster.getDrops())
		{
			total += d.getRate() * (d.getQtyMin() + d.getQtyMax()) / 2.0 * price.applyAsLong(d.getItemId());
		}
		return total;
	}

	public static double gpPerHour(double killsPerHour, double gpPerKill, Location location)
	{
		return killsPerHour * (gpPerKill + location.getBonusGpPerKill());
	}
}
