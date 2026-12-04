package com.slayercompanion.data;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Quest;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Integrity checks on the bundled Chaeldar task, location and safespot data. */
public class BundledDataTest
{
	private static final Gson GSON = new Gson();

	private static final String DIR = "/com/slayercompanion/";
	private static final Set<String> ALLOWED_TAGS = new HashSet<>(java.util.Arrays.asList(
		"Safespot", "Multi-combat", "Single-combat", "Catacombs bonus drops", "Wilderness", "Cannon allowed", Location.BOSS_TAG,
		Location.FEW_SPAWNS_TAG));

	private static <T> List<T> read(String file, java.lang.reflect.Type type) throws Exception
	{
		try (InputStreamReader r = new InputStreamReader(
			BundledDataTest.class.getResourceAsStream(DIR + file), StandardCharsets.UTF_8))
		{
			return new Gson().fromJson(r, type);
		}
	}

	private static List<SlayerTask> tasks() throws Exception
	{
		return read("tasks.json", new TypeToken<List<SlayerTask>>() {}.getType());
	}

	private static List<Location> locations() throws Exception
	{
		return read("locations.json", new TypeToken<List<Location>>() {}.getType());
	}

	private static List<Safespot> safespots() throws Exception
	{
		return read("safespots.json", new TypeToken<List<Safespot>>() {}.getType());
	}

	@Test
	public void everyTaskInTheGameIsCovered() throws Exception
	{
		GameData data = GameData.load(GSON, DIR);
		Map<String, Location> byId = new HashMap<>();
		for (Location l : locations())
		{
			assertNotNull(l.getId());
			assertTrue("duplicate location id " + l.getId(), byId.put(l.getId(), l) == null);
		}
		List<SlayerTask> tasks = tasks();
		for (SlayerTask t : tasks)
		{
			assertFalse(t.getName() + " has no masters", t.getMasters().isEmpty());
			assertFalse(t.getName() + " has no monsters", t.getMonsterIds().isEmpty());
			for (int id : t.getMonsterIds())
			{
				assertTrue(t.getName() + " monster " + id, data.monster(id).isPresent());
			}
			assertFalse(t.getName() + " has no locations", t.getLocationIds().isEmpty());
			for (String lid : t.getLocationIds())
			{
				Location l = byId.get(lid);
				assertNotNull(t.getName() + " location " + lid, l);
				assertEquals(t.getId(), l.getTaskId());
				assertTrue(l.getName() + " monster " + l.getMonsterId(), data.monster(l.getMonsterId()).isPresent());
				assertNotNull(l.getEntrance());
				for (String q : l.getQuestReqs())
				{
					Quest.valueOf(q);
				}
			}
			for (ItemNeed n : t.getRequiredItems())
			{
				assertFalse(n.getItemIds().isEmpty());
			}
			assertTrue(data.taskByName(t.getName()).isPresent());
		}
		// 152 = every assignable task and boss task in RuneLite's slayer Task list.
		assertTrue("only " + tasks.size() + " tasks", tasks.size() >= 152);
	}

	@Test
	public void safespotsReferenceKnownLocations() throws Exception
	{
		Set<String> ids = new HashSet<>();
		for (Location l : locations())
		{
			ids.add(l.getId());
		}
		for (Safespot s : safespots())
		{
			assertTrue("unknown location " + s.getLocationId(), ids.contains(s.getLocationId()));
			assertNotNull(s.getTile());
		}
	}

	@Test
	public void tagsAreFromAllowedSet() throws Exception
	{
		for (Location l : locations())
		{
			for (String tag : l.getTags())
			{
				assertTrue(l.getId() + " has tag " + tag, ALLOWED_TAGS.contains(tag));
			}
			// Combat type is left off where the wiki doesn't state it (mostly boss rooms), but never both.
			assertFalse(l.getId(), l.getTags().contains("Multi-combat") && l.getTags().contains("Single-combat"));
		}
	}

	@Test
	public void cannonNumbersMatchTheCannonTag() throws Exception
	{
		int cannonSpots = 0;
		for (Location l : locations())
		{
			boolean tagged = l.getTags().contains(Location.CANNON_TAG);
			assertEquals(l.getId() + " cannonSpeedFactor set iff tagged", tagged, l.getCannonSpeedFactor() > 0);
			assertEquals(l.getId(), tagged, l.isCannonAllowed());
			if (tagged)
			{
				cannonSpots++;
				assertTrue(l.getId() + " cannon is no slower than no cannon", l.getCannonSpeedFactor() >= l.getKillSpeedFactor());
				assertTrue(l.getId() + " cannonballs/hr", l.getCannonballsPerHour() > 0 && l.getCannonballsPerHour() <= 2000);
			}
			else
			{
				assertEquals(l.getId() + " cannonballs/hr", 0, l.getCannonballsPerHour(), 0);
			}
		}
		assertTrue(cannonSpots > 0);
	}

	@Test
	public void builtinSafespotsAreUnverifiedUnlessAPlayerSubmittedThem() throws Exception
	{
		for (Safespot s : safespots())
		{
			assertEquals("builtin", s.getSource());
			assertFalse(s.getNote() == null || s.getNote().isEmpty());
			if (s.isVerified())
			{
				assertTrue("a verified builtin spot credits the player who tested it", s.getNote().startsWith("Player-submitted"));
			}
		}
	}

	@Test
	public void takeMeThereUsesTheOutsideEntranceForCavesShortestPathCantEnter() throws Exception
	{
		Location kraken = locations().stream().filter(l -> l.getId().equals("cave-kraken--kraken-cove")).findFirst().get();
		assertTrue("routes to the surface", kraken.routeTarget().getY() < 5000);
		assertTrue("monster tile is unchanged", kraken.getEntrance().getY() > 9000);
	}

	@Test
	public void kalphiteCaveRoutesToItsOwnEntranceNotTheNeighbouringDungeon() throws Exception
	{
		Location cave = locations().stream().filter(l -> l.getId().equals("kalphite--kalphite-cave-task-only")).findFirst().get();
		// The entrance is a real in-cave tile Shortest Path reaches through the cave at 3321,3122,
		// so it routes there directly instead of to the Kalphite Lair tunnel (x 3483, plane 2).
		assertEquals(3316, cave.routeTarget().getX());
		assertEquals(9502, cave.routeTarget().getY());
		assertEquals(0, cave.routeTarget().getPlane());
	}

	@Test
	public void untradeableGearSaysHowToGetIt() throws Exception
	{
		GameData data = GameData.load(GSON, DIR);
		Equipment fireCape = data.equipment(6570).get();
		assertTrue(fireCape.getSource(), fireCape.getSource().contains("Fight Cave"));
		assertTrue(data.equipment(8850).get().getSource().contains("Warriors' Guild"));
		assertEquals(65, (int) data.equipment(11832).get().getSkillReqs().get("defence"));
		assertEquals(null, data.equipment(11832).get().getSource());
		Map<String, Integer> pegasian = data.equipment(13237).get().getSkillReqs();
		assertEquals(75, (int) pegasian.get("ranged"));
		assertEquals(75, (int) pegasian.get("defence"));
		for (Equipment e : data.allEquipment())
		{
			assertTrue(e.getName(), e.getSource() == null || e.getSource().length() <= 40);
		}
	}
}
