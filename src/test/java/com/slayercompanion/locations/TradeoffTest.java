package com.slayercompanion.locations;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.slayercompanion.data.Location;
import org.junit.Test;

public class TradeoffTest
{
	private static RankedLocation spot(String name, double xp, double profit, boolean cannon, double cost,
		double noCannonProfit)
	{
		Location l = new Location();
		l.setName(name);
		RankedLocation r = new RankedLocation();
		r.setLocation(l);
		r.setUsable(true);
		r.setXpPerHour(xp);
		r.setProfitPerHour(profit);
		r.setGpPerHour(profit + cost);
		r.setUsesCannon(cannon);
		r.setCannonCostPerHour(cost);
		r.setNoCannonProfitPerHour(cannon ? noCannonProfit : profit);
		r.setCannonPaysForItself(cannon && profit >= noCannonProfit);
		return r;
	}

	private static RankedLocation plain(String name, double xp, double profit)
	{
		return spot(name, xp, profit, false, 0, profit);
	}

	@Test
	public void mockupSentencesFastestMode()
	{
		RankedLocation lighthouse = spot("Lighthouse Dungeon", 40_000, 150_000, true, 210_000, 120_000);
		RankedLocation catacombs = plain("the Catacombs", 20_000, 235_000);
		assertEquals("About twice as fast as the Catacombs. Cannonballs cost about 210k an hour;"
			+ " the extra kills earn that back and a bit more.", Tradeoff.forBest(lighthouse, catacombs));
		assertEquals("Half the speed, but nothing to buy, and it makes the most money. Pick this to save cash.",
			Tradeoff.forOther(catacombs, lighthouse, true));
	}

	@Test
	public void mockupSentenceProfitModeRunnerUp()
	{
		RankedLocation catacombs = plain("the Catacombs", 20_000, 235_000);
		RankedLocation lighthouse = spot("Lighthouse Dungeon", 40_000, 150_000, true, 210_000, 120_000);
		assertEquals("About twice as fast with your cannon and still makes money after balls."
			+ " Finishes the task in about half the time for 85k less an hour.",
			Tradeoff.forOther(lighthouse, catacombs, false));
		assertEquals("Half the speed of Lighthouse Dungeon. No cannonballs to buy, and it makes about 85k more an hour.",
			Tradeoff.forBest(catacombs, lighthouse));
	}

	@Test
	public void cannonThatDoesNotPay()
	{
		RankedLocation r = spot("Lighthouse Dungeon", 40_000, 80_000, true, 210_000, 120_000);
		assertEquals("Cannonballs cost about 210k an hour, about 40k more than the extra kills earn.",
			Tradeoff.cannonSentence(r));
		RankedLocation loss = spot("Lighthouse Dungeon", 40_000, -10_000, true, 210_000, 120_000);
		assertEquals("About twice as fast with your cannon, but the balls cost more than it earns."
			+ " Finishes the task in about half the time for 30k less an hour.",
			Tradeoff.forOther(loss, plain("Catacombs", 20_000, 20_000), false));
	}

	@Test
	public void slowerAndPoorer()
	{
		RankedLocation best = plain("Best", 30_000, 100_000);
		assertEquals("About 30% slower and makes about 40k less an hour.",
			Tradeoff.forOther(plain("B", 21_000, 60_000), best, false));
		assertEquals("About 30% slower, for about the same money.",
			Tradeoff.forOther(plain("B", 21_000, 99_000), best, false));
		assertEquals("About as fast. Makes about 20k more an hour.",
			Tradeoff.forOther(plain("B", 29_500, 120_000), best, false));
		assertEquals("About 20% faster than B. Makes about 40k more an hour.",
			Tradeoff.forBest(best, plain("B", 25_000, 60_000)));
		assertEquals("About as fast as B.", Tradeoff.forBest(best, plain("B", 30_000, 100_000)));
	}

	@Test
	public void nullWhenNothingToCompare()
	{
		RankedLocation best = plain("Best", 30_000, 100_000);
		RankedLocation locked = plain("Locked", 30_000, 100_000);
		locked.setUsable(false);
		assertNull(Tradeoff.forOther(locked, best, false));
		assertNull(Tradeoff.forBest(best, null));
		assertNull(Tradeoff.forOther(plain("No data", 0, 0), best, false));
	}

	@Test
	public void speedPhrases()
	{
		assertEquals("About 3 times as fast", Tradeoff.speed(3.1, null));
		assertEquals("About twice as fast as X", Tradeoff.speed(2.0, "X"));
		assertEquals("About 30% faster than X", Tradeoff.speed(1.3, "X"));
		assertEquals("About 10% faster", Tradeoff.speed(1.06, null));
		assertEquals("About as fast", Tradeoff.speed(1.0, null));
		assertEquals("About 20% slower", Tradeoff.speed(0.8, null));
		assertEquals("Half the speed of X", Tradeoff.speed(0.5, "X"));
		assertEquals("About a third of the speed", Tradeoff.speed(0.33, null));
	}

	@Test
	public void compactGp()
	{
		assertEquals("850", Tradeoff.gp(847));
		assertEquals("85k", Tradeoff.gp(85_400));
		assertEquals("210k", Tradeoff.gp(-210_000));
		assertEquals("1.2m", Tradeoff.gp(1_234_000));
		assertEquals("2m", Tradeoff.gp(2_000_000));
	}
}
