package com.slayercompanion.locations;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.slayercompanion.data.ItemNeed;
import com.slayercompanion.data.Location;
import com.slayercompanion.data.Monster;
import com.slayercompanion.gear.OwnedItems;
import com.slayercompanion.data.WorldPointDto;
import com.slayercompanion.gear.Style;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class LocationRankerTest
{
	private static final WorldPoint PLAYER = new WorldPoint(3000, 3000, 0);

	private static Location loc(String id, String name, int x, int y, int plane)
	{
		Location l = new Location();
		l.setId(id);
		l.setName(name);
		WorldPointDto e = new WorldPointDto();
		e.setX(x);
		e.setY(y);
		e.setPlane(plane);
		l.setEntrance(e);
		return l;
	}

	private static List<RankedLocation> rank(List<Location> locs, Style style, Function<Location, Optional<String>> lock,
		Optional<String> konar, Set<String> safe)
	{
		return LocationRanker.rank(locs, style, PLAYER, lock, konar, l -> safe.contains(l.getId()), l -> 0, l -> 0);
	}

	private static final Function<Location, Optional<String>> OPEN = l -> Optional.empty();

	@Test
	public void lockedLocationsGoLastWithReason()
	{
		Location near = loc("near", "Near", 3001, 3000, 0);
		Location far = loc("far", "Far", 3050, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(near, far), Style.MELEE,
			l -> l == near ? Optional.of("Needs boots of stone") : Optional.empty(),
			Optional.empty(), Collections.emptySet());
		assertEquals("far", r.get(0).getLocation().getId());
		assertTrue(r.get(0).isUsable());
		assertFalse(r.get(1).isUsable());
		assertEquals("Needs boots of stone", r.get(1).getLockedReason());
		assertFalse(r.get(1).isRecommended());
	}

	@Test
	public void konarOnlyAllowsAssignedArea()
	{
		Location a = loc("a", "Kourend Catacombs", 3001, 3000, 0);
		Location b = loc("b", "Slayer Tower", 3002, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(b, a), Style.MELEE, OPEN,
			Optional.of("kourend catacombs"), Collections.emptySet());
		assertEquals("a", r.get(0).getLocation().getId());
		assertTrue(r.get(0).isUsable());
		assertFalse(r.get(1).isUsable());
		assertEquals("Not your Konar location", r.get(1).getLockedReason());
	}

	@Test
	public void konarWithNoMatchLocksNothing()
	{
		Location a = loc("a", "Slayer Tower", 3001, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(a), Style.MELEE, OPEN,
			Optional.of("Nowhere Land"), Collections.emptySet());
		assertTrue(r.get(0).isUsable());
	}

	private static Location wild(String id, String name, int x, int y)
	{
		Location l = loc(id, name, x, y, 0);
		l.setTags(new java.util.ArrayList<>(Arrays.asList("Wilderness")));
		return l;
	}

	@Test
	public void closerWildernessSpotRanksBelowFartherSafeSpot()
	{
		Location ruins = wild("ruins", "Demonic Ruins", 3001, 3000);
		Location far = loc("far", "Brimhaven Dungeon", 3100, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(ruins, far), Style.MELEE, OPEN, Optional.empty(),
			Collections.emptySet());
		assertEquals("far", r.get(0).getLocation().getId());
		assertTrue(r.get(0).isRecommended());
		assertEquals("ruins", r.get(1).getLocation().getId());
		assertTrue(r.get(1).isUsable());
		assertFalse(r.get(1).isRecommended());
		// The Wilderness spot is nearer, so the pick is not "Closest".
		assertFalse(r.get(0).getWhy().contains("Closest"));
	}

	@Test
	public void bestWildernessSpotRecommendedWhenOnlyWildernessUsable()
	{
		Location near = wild("near", "Lava Maze", 3010, 3000);
		Location far = wild("far", "Demonic Ruins", 3100, 3000);
		Location locked = loc("locked", "Safe Dungeon", 3001, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(far, locked, near), Style.MELEE,
			l -> l == locked ? Optional.of("Needs a quest") : Optional.empty(), Optional.empty(), Collections.emptySet());
		assertEquals("near", r.get(0).getLocation().getId());
		assertTrue(r.get(0).isRecommended());
		assertEquals("Closest", r.get(0).getWhy());
		assertEquals("far", r.get(1).getLocation().getId());
		assertEquals("locked", r.get(2).getLocation().getId());
	}

	@Test
	public void konarWildernessAssignmentStillChosen()
	{
		Location ruins = wild("ruins", "Demonic Ruins", 3100, 3000);
		Location safe = loc("safe", "Chasm of Fire", 3001, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(safe, ruins), Style.MELEE, OPEN,
			Optional.of("Demonic Ruins"), Collections.emptySet());
		assertEquals("ruins", r.get(0).getLocation().getId());
		assertTrue(r.get(0).isRecommended());
		assertFalse(r.get(1).isUsable());
	}

	@Test
	public void safespotFirstForRanged()
	{
		Location near = loc("near", "Near", 3001, 3000, 0);
		Location safe = loc("safe", "Safe", 3100, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(near, safe), Style.RANGED, OPEN, Optional.empty(),
			new HashSet<>(Arrays.asList("safe")));
		assertEquals("safe", r.get(0).getLocation().getId());
		assertTrue(r.get(0).isHasSafespot());
	}

	@Test
	public void safespotIgnoredForMelee()
	{
		Location near = loc("near", "Near", 3001, 3000, 0);
		Location safe = loc("safe", "Safe", 3100, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(safe, near), Style.MELEE, OPEN, Optional.empty(),
			new HashSet<>(Arrays.asList("safe")));
		assertEquals("near", r.get(0).getLocation().getId());
	}

	@Test
	public void farLocationsAreStillOrderedByDistance()
	{
		Location far = loc("f", "F", 3300, 3000, 0);
		Location farther = loc("ff", "FF", 3600, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(farther, far), Style.MELEE, OPEN, Optional.empty(),
			Collections.emptySet());
		assertEquals("f", r.get(0).getLocation().getId());
		assertEquals(90, r.get(0).getTravelSeconds(), 0.001);
		assertEquals(180, r.get(1).getTravelSeconds(), 0.001);
	}

	@Test
	public void planeChangeAddsThirtySeconds()
	{
		Location plane = loc("p", "P", 3010, 3000, 1);
		List<RankedLocation> r = rank(Arrays.asList(plane), Style.MELEE, OPEN, Optional.empty(), Collections.emptySet());
		assertEquals(3 + 30, r.get(0).getTravelSeconds(), 0.001);
	}

	@Test
	public void undergroundEntranceUsesOverworldEquivalent()
	{
		// 3020,9400 underground lies under 3020,3000: 20 tiles east -> 6 s, plus 30 s level change
		Location dungeon = loc("d", "D", 3020, 9400, 0);
		List<RankedLocation> r = rank(Arrays.asList(dungeon), Style.MELEE, OPEN, Optional.empty(), Collections.emptySet());
		assertEquals(6 + 30, r.get(0).getTravelSeconds(), 0.001);
	}

	@Test
	public void tiedTravelIsNotCalledClosest()
	{
		Location a = loc("a", "A", 3010, 3000, 0);
		Location b = loc("b", "B", 2990, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(a, b), Style.MELEE, OPEN, Optional.empty(), Collections.emptySet());
		assertEquals("Best available", r.get(0).getWhy());
	}

	@Test
	public void travelIsChebyshevTimesPointThree()
	{
		Location l = loc("a", "A", 3010, 3004, 0);
		List<RankedLocation> r = rank(Arrays.asList(l), Style.MELEE, OPEN, Optional.empty(), Collections.emptySet());
		assertEquals(3.0, r.get(0).getTravelSeconds(), 0.001);
	}

	@Test
	public void recommendedWhyText()
	{
		Location near = loc("near", "Near", 3001, 3000, 0);
		Location safe = loc("safe", "Safe", 3002, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(near, safe), Style.RANGED, OPEN, Optional.empty(),
			new HashSet<>(Arrays.asList("safe", "near")));
		assertTrue(r.get(0).isRecommended());
		assertEquals("Safespot · Closest", r.get(0).getWhy());
		assertFalse(r.get(1).isRecommended());
	}

	@Test
	public void recommendedWhySingleAndFallback()
	{
		Location a = loc("a", "A", 3001, 3000, 0);
		List<RankedLocation> melee = rank(Arrays.asList(a), Style.MELEE, OPEN, Optional.empty(), Collections.emptySet());
		assertEquals("Closest", melee.get(0).getWhy());

		// Safespot chosen but farther than a locked-out... usable but not closest
		Location close = loc("close", "Close", 3001, 3000, 0);
		Location safe = loc("safe", "Safe", 3100, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(close, safe), Style.MAGIC, OPEN, Optional.empty(),
			new HashSet<>(Arrays.asList("safe")));
		assertEquals("Safespot", r.get(0).getWhy());
	}

	@Test
	public void noLocationsReturnsEmptyList()
	{
		assertTrue(rank(Collections.emptyList(), Style.MELEE, OPEN, Optional.empty(), Collections.emptySet()).isEmpty());
	}

	@Test
	public void allLockedMeansNoRecommendation()
	{
		Location a = loc("a", "A", 3001, 3000, 0);
		List<RankedLocation> r = rank(Arrays.asList(a), Style.MELEE, l -> Optional.of("x"), Optional.empty(),
			Collections.emptySet());
		assertFalse(r.get(0).isRecommended());
	}

	@Test
	public void routedTimeBeatsStraightLine()
	{
		// Straight-line, "far" is 10 minutes away; Shortest Path knows a teleport that makes it 1 minute.
		Location near = loc("near", "Near", 3300, 3000, 0); // 90 s on foot
		Location far = loc("far", "Far", 1000, 3000, 0);
		List<RankedLocation> r = LocationRanker.rank(Arrays.asList(near, far), Style.MELEE, PLAYER, OPEN,
			Optional.empty(), l -> false, l -> 0, l -> 0,
			l -> l == far ? java.util.OptionalDouble.of(60) : java.util.OptionalDouble.empty());
		assertEquals("far", r.get(0).getLocation().getId());
		assertEquals(60, r.get(0).getTravelSeconds(), 0.001);
		assertTrue(r.get(0).isTravelRouted());
		assertFalse(r.get(1).isTravelRouted());
	}

	@Test
	public void bossLocationRanksAlongsideNormalSpotsAndLocksOnItsRequirements()
	{
		Location spot = loc("gargoyles--slayer-tower", "Slayer Tower", 3420, 3540, 0);
		spot.setKillSpeedFactor(1);
		Location boss = loc("gargoyles--grotesque-guardians", "Grotesque Guardians", 3428, 3538, 2);
		boss.setTags(Arrays.asList("Boss", "Single-combat"));
		boss.setKillSpeedFactor(1);
		boss.setOverheadSeconds(120);
		Map<String, Integer> skills = new HashMap<>();
		skills.put("slayer", 75);
		boss.setSkillReqs(skills);
		ItemNeed key = new ItemNeed();
		key.setName("brittle key");
		key.getItemIds().add(21726);
		boss.setItemReqs(Collections.singletonList(key));
		assertTrue(boss.isBoss());
		assertFalse(spot.isBoss());

		Monster gargoyle = new Monster();
		gargoyle.setHitpoints(105);
		gargoyle.setSlayerXp(105);
		Monster dusk = new Monster();
		dusk.setHitpoints(1350);
		dusk.setSlayerXp(1350);
		Function<Location, Monster> monster = l -> l == boss ? dusk : gargoyle;

		OwnedItems noKey = new OwnedItems();
		OwnedItems withKey = new OwnedItems();
		withKey.updateInventory(Collections.singletonMap(21726, 1));
		for (int slayer : new int[]{74, 75})
		{
			for (OwnedItems owned : Arrays.asList(noKey, withKey))
			{
				int level = slayer;
				List<RankedLocation> r = LocationRanker.rank(Arrays.asList(boss, spot), Style.MELEE, PLAYER,
					l -> Requirements.lockReason(l, s -> "slayer".equals(s) ? level : -1, q -> true, q -> q, owned),
					Optional.empty(), l -> false,
					l -> Estimates.xpPerHour(Estimates.killsPerHour(10, monster.apply(l), l), monster.apply(l)),
					l -> 0);
				assertEquals(2, r.size());
				RankedLocation b = r.stream().filter(x -> x.getLocation() == boss).findFirst().get();
				if (slayer < 75)
				{
					assertEquals("Needs 75 Slayer", b.getLockedReason());
				}
				else if (owned == noKey)
				{
					assertEquals("Needs brittle key", b.getLockedReason());
				}
				else
				{
					assertTrue(b.isUsable());
					assertTrue(b.getXpPerHour() > 0);
					assertTrue(Double.isFinite(b.getXpPerHour()));
				}
				assertTrue(r.get(0).isUsable());
			}
		}
	}

	// ---- rank by XP / profit, cannon ----

	/** Dagannoth-like: 70 HP, 70 XP, 5 DPS + 4 s overhead = 200 kills/hr before the spot's factor. */
	private static final Monster DAGANNOTH = dagannoth();
	private static final double BALL_PRICE = 210;

	private static Monster dagannoth()
	{
		Monster m = new Monster();
		m.setHitpoints(70);
		m.setSlayerXp(70);
		return m;
	}

	private static Location lighthouse()
	{
		Location l = loc("lighthouse", "Lighthouse Dungeon", 3100, 3000, 0);
		l.setOverheadSeconds(4);
		l.setKillSpeedFactor(1.2);
		l.setCannonSpeedFactor(2.0);
		l.setCannonballsPerHour(1000);
		l.setTags(new java.util.ArrayList<>(Arrays.asList("Multi-combat", Location.CANNON_TAG)));
		return l;
	}

	private static Location catacombs()
	{
		Location l = loc("catacombs", "Catacombs of Kourend", 3001, 3000, 0);
		l.setOverheadSeconds(4);
		l.setKillSpeedFactor(1.2);
		l.setBonusGpPerKill(1000);
		l.setTags(new java.util.ArrayList<>(Arrays.asList("Multi-combat")));
		return l;
	}

	/** 2,000 gp of loot a kill, plus the spot's bonus; Lighthouse with cannon 400 kills/hr, others 240. */
	private static List<RankedLocation> dagannothRank(RankBy by, boolean cannon)
	{
		return LocationRanker.rank(Arrays.asList(catacombs(), lighthouse()), Style.MELEE, PLAYER, OPEN,
			Optional.empty(), l -> false, l -> java.util.OptionalDouble.empty(), by, cannon, BALL_PRICE,
			(l, c) -> Estimates.xpPerHour(Estimates.killsPerHour(5, DAGANNOTH, l, c), DAGANNOTH),
			(l, c) -> Estimates.gpPerHour(Estimates.killsPerHour(5, DAGANNOTH, l, c), 2000, l));
	}

	private static RankedLocation byId(List<RankedLocation> r, String id)
	{
		return r.stream().filter(x -> x.getLocation().getId().equals(id)).findFirst().get();
	}

	@Test
	public void fastestXpPicksLighthouseWithCannonOverCatacombs()
	{
		List<RankedLocation> r = dagannothRank(RankBy.FASTEST_XP, true);
		RankedLocation top = r.get(0);
		assertEquals("lighthouse", top.getLocation().getId());
		assertTrue(top.isRecommended());
		assertTrue(top.isUsesCannon());
		assertEquals(400 * 70, top.getXpPerHour(), 0.01);
		assertEquals(240 * 70, top.getNoCannonXpPerHour(), 0.01);
		assertEquals(210_000, top.getCannonCostPerHour(), 0.01);
		assertEquals(800_000 - 210_000, top.getProfitPerHour(), 0.01);
		assertEquals("Fastest with your cannon", top.getWhy());
		assertFalse(byId(r, "catacombs").isUsesCannon());
	}

	@Test
	public void withoutCannonTheTieGoesToTheCloserSpot()
	{
		// Both 240 kills/hr: XP ties, so the shorter trip wins.
		List<RankedLocation> r = dagannothRank(RankBy.FASTEST_XP, false);
		assertEquals("catacombs", r.get(0).getLocation().getId());
		assertFalse(r.get(1).isUsesCannon());
		assertEquals(0, r.get(1).getCannonCostPerHour(), 0.001);
		assertEquals("Fastest", r.get(0).getWhy());
	}

	@Test
	public void mostProfitPicksCatacombs()
	{
		List<RankedLocation> r = dagannothRank(RankBy.MOST_PROFIT, true);
		assertEquals("catacombs", r.get(0).getLocation().getId());
		assertEquals(240 * 3000, r.get(0).getProfitPerHour(), 0.01);
		assertEquals("Most profit", r.get(0).getWhy());
		assertEquals("lighthouse", r.get(1).getLocation().getId());
	}

	@Test
	public void cannonPaysForItselfWhenExtraLootCoversBalls()
	{
		RankedLocation lh = byId(dagannothRank(RankBy.FASTEST_XP, true), "lighthouse");
		// 590k with cannon after balls vs 480k without.
		assertEquals(480_000, lh.getNoCannonProfitPerHour(), 0.01);
		assertTrue(lh.isCannonPaysForItself());
		assertFalse(byId(dagannothRank(RankBy.FASTEST_XP, true), "catacombs").isCannonPaysForItself());

		// Cheap loot: 400 x 500 - 210k = -10k with the cannon, 120k without.
		List<RankedLocation> poor = LocationRanker.rank(Arrays.asList(lighthouse()), Style.MELEE, PLAYER, OPEN,
			Optional.empty(), l -> false, l -> java.util.OptionalDouble.empty(), RankBy.FASTEST_XP, true, BALL_PRICE,
			(l, c) -> Estimates.xpPerHour(Estimates.killsPerHour(5, DAGANNOTH, l, c), DAGANNOTH),
			(l, c) -> Estimates.gpPerHour(Estimates.killsPerHour(5, DAGANNOTH, l, c), 500, l));
		assertTrue(poor.get(0).isUsesCannon());
		assertFalse(poor.get(0).isCannonPaysForItself());
	}

	private static List<RankedLocation> rankBy(List<Location> locs, Style style, RankBy by, Set<String> safe,
		Map<String, Double> xp, Map<String, Double> profit)
	{
		return LocationRanker.rank(locs, style, PLAYER, OPEN, Optional.empty(), l -> safe.contains(l.getId()),
			l -> java.util.OptionalDouble.empty(), by, false, 0,
			(l, c) -> xp.getOrDefault(l.getId(), 0.0), (l, c) -> profit.getOrDefault(l.getId(), 0.0));
	}

	private static Map<String, Double> values(Object... kv)
	{
		Map<String, Double> m = new HashMap<>();
		for (int i = 0; i < kv.length; i += 2)
		{
			m.put((String) kv[i], ((Number) kv[i + 1]).doubleValue());
		}
		return m;
	}

	@Test
	public void nearTieOnProfitGoesToTheFasterSpot()
	{
		Location rich = loc("rich", "Rich", 3001, 3000, 0);
		Location quick = loc("quick", "Quick", 3100, 3000, 0);
		// 95k is within 10% of 100k, and 30k XP/hr beats 20k.
		List<RankedLocation> r = rankBy(Arrays.asList(rich, quick), Style.MELEE, RankBy.MOST_PROFIT,
			Collections.emptySet(), values("rich", 20_000, "quick", 30_000), values("rich", 100_000, "quick", 95_000));
		assertEquals("quick", r.get(0).getLocation().getId());
		assertEquals("Faster, similar profit", r.get(0).getWhy());

		// 85k is more than 10% behind: profit decides.
		r = rankBy(Arrays.asList(rich, quick), Style.MELEE, RankBy.MOST_PROFIT,
			Collections.emptySet(), values("rich", 20_000, "quick", 30_000), values("rich", 100_000, "quick", 85_000));
		assertEquals("rich", r.get(0).getLocation().getId());
		assertEquals("Most profit", r.get(0).getWhy());
	}

	@Test
	public void ordersTheWholeListByMeasure()
	{
		Location a = loc("a", "A", 3001, 3000, 0);
		Location b = loc("b", "B", 3002, 3000, 0);
		Location c = loc("c", "C", 3003, 3000, 0);
		List<RankedLocation> r = rankBy(Arrays.asList(a, b, c), Style.MELEE, RankBy.FASTEST_XP,
			Collections.emptySet(), values("a", 10_000, "b", 30_000, "c", 20_000), values());
		assertEquals(Arrays.asList("b", "c", "a"), ids(r));
		assertEquals("Fastest", r.get(0).getWhy());
	}

	@Test
	public void closestIgnoresXpAndProfit()
	{
		Location near = loc("near", "Near", 3001, 3000, 0);
		Location far = loc("far", "Far", 3100, 3000, 0);
		List<RankedLocation> r = rankBy(Arrays.asList(far, near), Style.MELEE, RankBy.CLOSEST,
			Collections.emptySet(), values("far", 90_000, "near", 10_000), values("far", 900_000));
		assertEquals("near", r.get(0).getLocation().getId());
		assertEquals("Closest", r.get(0).getWhy());
	}

	@Test
	public void safespotBreaksNearTiesForRangedOnly()
	{
		Location open = loc("open", "Open", 3001, 3000, 0);
		Location safe = loc("safe", "Safe", 3100, 3000, 0);
		Set<String> safespots = new HashSet<>(Arrays.asList("safe"));
		// 28k is within 10% of 30k: the safespot wins for ranged.
		Map<String, Double> close = values("open", 30_000, "safe", 28_000);
		List<RankedLocation> ranged = rankBy(Arrays.asList(open, safe), Style.RANGED, RankBy.FASTEST_XP, safespots,
			close, values());
		assertEquals("safe", ranged.get(0).getLocation().getId());
		assertEquals("Nearly fastest · Safespot", ranged.get(0).getWhy());
		assertEquals("open", rankBy(Arrays.asList(open, safe), Style.MELEE, RankBy.FASTEST_XP, safespots,
			close, values()).get(0).getLocation().getId());
		// 20k is not a near tie: speed wins even for ranged.
		assertEquals("open", rankBy(Arrays.asList(open, safe), Style.RANGED, RankBy.FASTEST_XP, safespots,
			values("open", 30_000, "safe", 20_000), values()).get(0).getLocation().getId());
	}

	@Test
	public void wildernessStillSinksWhenRankingByXp()
	{
		Location ruins = wild("ruins", "Demonic Ruins", 3001, 3000);
		Location slow = loc("slow", "Slow Dungeon", 3100, 3000, 0);
		List<RankedLocation> r = rankBy(Arrays.asList(ruins, slow), Style.MELEE, RankBy.FASTEST_XP,
			Collections.emptySet(), values("ruins", 90_000, "slow", 10_000), values("ruins", 900_000));
		assertEquals("slow", r.get(0).getLocation().getId());
		assertEquals("Fastest", r.get(0).getWhy());
		assertEquals("ruins", r.get(1).getLocation().getId());
		assertTrue(r.get(1).isUsable());
	}

	@Test
	public void konarStillWinsWhenRankingByProfit()
	{
		Location ruins = wild("ruins", "Demonic Ruins", 3100, 3000);
		Location rich = loc("rich", "Chasm of Fire", 3001, 3000, 0);
		List<RankedLocation> r = LocationRanker.rank(Arrays.asList(rich, ruins), Style.MELEE, PLAYER, OPEN,
			Optional.of("Demonic Ruins"), l -> false, l -> java.util.OptionalDouble.empty(), RankBy.MOST_PROFIT,
			false, 0, (l, c) -> l == rich ? 90_000 : 1_000, (l, c) -> l == rich ? 900_000 : 1_000);
		assertEquals("ruins", r.get(0).getLocation().getId());
		assertTrue(r.get(0).isRecommended());
		assertFalse(r.get(1).isUsable());
		assertEquals("Not your Konar location", r.get(1).getLockedReason());
		assertEquals(null, r.get(1).getTradeoff());
	}

	@Test
	public void tradeoffSentencesForDagannoth()
	{
		List<RankedLocation> fast = dagannothRank(RankBy.FASTEST_XP, true);
		assertEquals("About 70% faster than Catacombs of Kourend. Cannonballs cost about 210k an hour;"
			+ " the extra kills earn that back and a bit more.", fast.get(0).getTradeoff());
		assertEquals("About 40% slower, but nothing to buy, and it makes the most money. Pick this to save cash.",
			fast.get(1).getTradeoff());

		List<RankedLocation> profit = dagannothRank(RankBy.MOST_PROFIT, true);
		assertEquals("About 40% slower than Lighthouse Dungeon. No cannonballs to buy, and it makes about 130k"
			+ " more an hour.", profit.get(0).getTradeoff());
		assertEquals("About 70% faster with your cannon and still makes money after balls."
			+ " Makes about 130k less an hour.", profit.get(1).getTradeoff());
	}

	private static List<String> ids(List<RankedLocation> r)
	{
		List<String> out = new java.util.ArrayList<>();
		for (RankedLocation x : r)
		{
			out.add(x.getLocation().getId());
		}
		return out;
	}
}
