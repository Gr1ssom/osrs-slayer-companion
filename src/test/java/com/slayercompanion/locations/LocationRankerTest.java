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
}
