package com.slayercompanion.locations;

import java.util.ArrayList;
import java.util.List;

/**
 * The plain sentence under each Where to go card: how a spot compares with the Best pick (or, on the Best
 * pick, with the runner-up) on speed and money. Rounded, human ratios ("about 30% faster", "half the speed")
 * and compact GP ("210k"). At most two short sentences; null when there is nothing useful to say.
 */
public final class Tradeoff
{
	/** Profit differences below this (or 5% of the larger figure) read as "about the same money". */
	static final double SAME_MONEY_GP = 5_000;

	private Tradeoff()
	{
	}

	/** The Best pick against the runner-up, which it names. */
	public static String forBest(RankedLocation best, RankedLocation runnerUp)
	{
		if (!comparable(best, runnerUp))
		{
			return null;
		}
		double ratio = best.getXpPerHour() / runnerUp.getXpPerHour();
		String first = speed(ratio, runnerUp.getLocation().getName()) + ".";
		String second;
		double diff = best.getProfitPerHour() - runnerUp.getProfitPerHour();
		boolean differs = Math.abs(diff) >= sameMoney(best, runnerUp);
		if (best.isUsesCannon())
		{
			second = cannonSentence(best);
		}
		else if (runnerUp.isUsesCannon())
		{
			second = "No cannonballs to buy" + (!differs ? "."
				: diff > 0 ? ", and it makes about " + gp(diff) + " more an hour."
				: ", but it makes about " + gp(-diff) + " less an hour.");
		}
		else if (differs)
		{
			second = "Makes about " + gp(Math.abs(diff)) + (diff > 0 ? " more" : " less") + " an hour.";
		}
		else
		{
			second = null;
		}
		return second == null ? first : first + " " + second;
	}

	/**
	 * Another spot against the Best pick (not named: the card above is it).
	 *
	 * @param makesMost this spot has the highest profit/hr of the usable spots
	 */
	public static String forOther(RankedLocation spot, RankedLocation best, boolean makesMost)
	{
		if (!comparable(spot, best))
		{
			return null;
		}
		double ratio = spot.getXpPerHour() / best.getXpPerHour();
		double diff = spot.getProfitPerHour() - best.getProfitPerHour();
		boolean differs = Math.abs(diff) >= sameMoney(spot, best);
		String speed = speed(ratio, null);

		if (ratio < 0.95)
		{
			List<String> pros = new ArrayList<>();
			boolean nothingToBuy = best.isUsesCannon() && !spot.isUsesCannon();
			if (nothingToBuy)
			{
				pros.add("nothing to buy");
			}
			boolean moreMoney = makesMost || (differs && diff > 0);
			if (makesMost)
			{
				pros.add("it makes the most money");
			}
			else if (moreMoney)
			{
				pros.add("it makes about " + gp(diff) + " more an hour");
			}
			if (!pros.isEmpty())
			{
				return speed + ", but " + String.join(", and ", pros) + "."
					+ (nothingToBuy && moreMoney ? " Pick this to save cash." : "");
			}
			return speed + (differs ? " and makes about " + gp(-diff) + " less an hour." : ", for about the same money.");
		}

		String first = speed;
		if (spot.isUsesCannon() && ratio >= 1.05)
		{
			first += " with your cannon";
		}
		if (spot.isUsesCannon())
		{
			first += spot.getProfitPerHour() > 0 ? " and still makes money after balls"
				: ", but the balls cost more than it earns";
		}
		first += ".";
		if (!differs)
		{
			return first;
		}
		if (diff < 0)
		{
			String time = ratio >= 1.75 ? timeShare(1 / ratio) : null;
			return first + " " + (time != null
				? "Finishes the task in about " + time + " for " + gp(-diff) + " less an hour."
				: "Makes about " + gp(-diff) + " less an hour.");
		}
		return first + " Makes about " + gp(diff) + " more an hour.";
	}

	private static boolean comparable(RankedLocation a, RankedLocation b)
	{
		return a != null && b != null && a.isUsable() && b.isUsable()
			&& a.getXpPerHour() > 0 && b.getXpPerHour() > 0
			&& a.getLocation() != null && b.getLocation() != null;
	}

	private static double sameMoney(RankedLocation a, RankedLocation b)
	{
		return Math.max(SAME_MONEY_GP, 0.05 * Math.max(Math.abs(a.getProfitPerHour()), Math.abs(b.getProfitPerHour())));
	}

	/** "Cannonballs cost about 210k an hour; the extra kills earn that back and a bit more." */
	static String cannonSentence(RankedLocation r)
	{
		double cost = r.getCannonCostPerHour();
		if (cost <= 0)
		{
			return null;
		}
		String start = "Cannonballs cost about " + gp(cost) + " an hour";
		double surplus = r.getProfitPerHour() - r.getNoCannonProfitPerHour();
		if (!r.isCannonPaysForItself())
		{
			return start + ", about " + gp(-surplus) + " more than the extra kills earn.";
		}
		return start + "; the extra kills earn that back" + (surplus >= 0.1 * cost ? " and a bit more." : ".");
	}

	/**
	 * Speed of a spot relative to another, as a phrase that starts a sentence. With a name it reads
	 * "About twice as fast as X"; without, "About twice as fast".
	 */
	static String speed(double ratio, String than)
	{
		String as = than == null ? "" : " as " + than;
		String thanX = than == null ? "" : " than " + than;
		String of = than == null ? "" : " of " + than;
		if (ratio >= 2.75)
		{
			return "About " + Math.round(ratio) + " times as fast" + as;
		}
		if (ratio >= 1.75)
		{
			return "About twice as fast" + as;
		}
		if (ratio >= 1.05)
		{
			return "About " + tens(ratio - 1) + "% faster" + thanX;
		}
		if (ratio > 0.95)
		{
			return "About as fast" + as;
		}
		if (ratio >= 0.6)
		{
			return "About " + tens(1 - ratio) + "% slower" + thanX;
		}
		if (ratio >= 0.42)
		{
			return "Half the speed" + of;
		}
		if (ratio >= 0.29)
		{
			return "About a third of the speed" + of;
		}
		return "Under a third of the speed" + of;
	}

	/** Share of the time taken, for "Finishes the task in about half the time". */
	static String timeShare(double share)
	{
		if (share > 0.42)
		{
			return "half the time";
		}
		if (share > 0.29)
		{
			return "a third of the time";
		}
		return "a quarter of the time";
	}

	/** Nearest 10%, at least 10. */
	private static long tens(double fraction)
	{
		return Math.max(10, Math.round(fraction * 10) * 10);
	}

	/** Compact GP: "850", "85k", "210k", "1.2m". */
	static String gp(double value)
	{
		double v = Math.abs(value);
		if (v < 1_000)
		{
			return Long.toString(Math.round(v / 10) * 10);
		}
		if (v < 999_500)
		{
			return Math.round(v / 1000) + "k";
		}
		double m = Math.round(v / 100_000) / 10.0;
		return (m == Math.rint(m) ? Long.toString((long) m) : Double.toString(m)) + "m";
	}
}
