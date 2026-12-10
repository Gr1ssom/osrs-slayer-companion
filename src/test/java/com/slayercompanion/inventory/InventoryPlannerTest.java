package com.slayercompanion.inventory;

import com.google.gson.Gson;
import com.slayercompanion.data.Equipment;
import com.slayercompanion.data.ItemNeed;
import com.slayercompanion.data.Location;
import com.slayercompanion.data.Monster;
import com.slayercompanion.data.WorldPointDto;
import com.slayercompanion.gear.CombatStats;
import com.slayercompanion.gear.Loadout;
import com.slayercompanion.gear.OwnedItems;
import com.slayercompanion.gear.Style;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.runelite.api.Quest;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class InventoryPlannerTest
{
	private static final List<Teleport> TELEPORTS = Teleports.load(new Gson());
	/** A spot just south of Ardougne's teleport landing. */
	private static final Location NEAR_ARDOUGNE = spot("Ardougne spot", 2662, 3280);

	private static Location spot(String name, int x, int y)
	{
		Location l = new Location();
		l.setId(name);
		l.setName(name);
		WorldPointDto p = new WorldPointDto();
		p.setX(x);
		p.setY(y);
		l.setEntrance(p);
		return l;
	}

	private static CombatStats stats(int magic, int prayer)
	{
		return new CombatStats(80, 80, 80, 80, magic, 80, prayer, 80);
	}

	private static OwnedItems bank(int... idQty)
	{
		Map<Integer, Integer> m = new HashMap<>();
		for (int i = 0; i < idQty.length; i += 2)
		{
			m.put(idQty[i], idQty[i + 1]);
		}
		OwnedItems o = new OwnedItems();
		o.updateBank(m, Instant.now());
		return o;
	}

	private static Loadout melee(Equipment... worn)
	{
		Loadout l = new Loadout();
		l.setStyle(Style.MELEE);
		for (Equipment e : worn)
		{
			l.getBySlot().put(e.getSlot(), e);
		}
		return l;
	}

	private static InventoryPlanner.Request.RequestBuilder request(Location where, CombatStats s, Set<String> quests,
		OwnedItems owned)
	{
		return InventoryPlanner.Request.builder().location(where).loadout(melee()).stats(s)
			.questDone(quests::contains).owned(owned).teleports(TELEPORTS);
	}

	private static Optional<InventoryPlan.Line> line(InventoryPlan p, String labelStart)
	{
		return p.getLines().stream().filter(l -> l.getLabel().startsWith(labelStart)).findFirst();
	}

	@Test
	public void teleportNeedsTheQuestAsWellAsTheMagicLevel()
	{
		OwnedItems runes = bank(ItemID.LAWRUNE, 100, ItemID.WATERRUNE, 100, ItemID.AIRRUNE, 100);
		// 60 Magic but no Plague City: Ardougne Teleport is out, so the next nearest spell is suggested.
		InventoryPlan without = InventoryPlanner.plan(request(NEAR_ARDOUGNE, stats(60, 70), Set.of(), runes).build());
		assertFalse(line(without, "Ardougne Teleport").isPresent());
		assertTrue(line(without, "Camelot Teleport").isPresent());

		InventoryPlan with = InventoryPlanner.plan(request(NEAR_ARDOUGNE, stats(60, 70),
			Set.of(Quest.PLAGUE_CITY.name()), runes).build());
		InventoryPlan.Line tele = line(with, "Ardougne Teleport runes").get();
		assertTrue(tele.isHave());
		assertEquals("two rune types, no rune pouch", 2, tele.getSlots());
		assertTrue(tele.getReason().contains("~25 tiles"));
	}

	@Test
	public void ownedJewelleryWorksWithoutAnyMagicLevel()
	{
		// The Stronghold Slayer Cave teleport has no quest requirement.
		Location stronghold = spot("Stronghold Slayer Cave", 2431, 3425);
		InventoryPlan p = InventoryPlanner.plan(request(stronghold, stats(1, 70), Set.of(), bank(ItemID.SLAYER_RING_8, 1)).build());
		InventoryPlan.Line l = p.getLines().get(0);
		assertEquals("Slayer ring: Stronghold Slayer Cave", l.getLabel());
		assertEquals(1, l.getSlots());
		assertTrue(l.isHave());
	}

	@Test
	public void runePouchHoldsTheTeleportRunesInOneSlot()
	{
		OwnedItems owned = bank(ItemID.LAWRUNE, 100, ItemID.AIRRUNE, 100, ItemID.BH_RUNE_POUCH, 1);
		InventoryPlan p = InventoryPlanner.plan(request(spot("Camelot", 2757, 3478), stats(50, 70), Set.of(), owned).build());
		InventoryPlan.Line l = line(p, "Camelot Teleport runes").get();
		assertEquals(1, l.getSlots());
	}

	@Test
	public void dungeonLandingTeleportsCompareByTheSurfaceAboveThem()
	{
		// The wiki gives the Fremennik Slayer Dungeon ring teleport inside the dungeon (2802, 9999).
		Location dungeon = spot("Fremennik Slayer Dungeon", 2806, 10002);
		InventoryPlan p = InventoryPlanner.plan(request(dungeon, stats(1, 70), Set.of(), bank(ItemID.SLAYER_RING_8, 1)).build());
		assertEquals("Slayer ring: Fremennik Slayer Dungeon", p.getLines().get(0).getLabel());
		assertTrue(p.getLines().get(0).getReason(), p.getLines().get(0).getReason().contains("~4 tiles"));
	}

	@Test
	public void slayerTowerRingTeleportNeedsPriestInPeril()
	{
		Location tower = spot("Slayer Tower", 3428, 3543);
		OwnedItems ring = bank(ItemID.SLAYER_RING_8, 1);
		assertFalse(InventoryPlanner.plan(request(tower, stats(1, 70), Set.of(), ring).build()).getLines().stream()
			.anyMatch(l -> l.getLabel().equals("Slayer ring: Slayer Tower")));
		assertEquals("Slayer ring: Slayer Tower", InventoryPlanner.plan(request(tower, stats(1, 70),
			Set.of(Quest.PRIEST_IN_PERIL.name()), ring).build()).getLines().get(0).getLabel());
	}

	@Test
	public void kourendCastleTeleportUsesItsCurrentLevelAndRunes()
	{
		// Changed in January 2024: level 69 -> 48, runes 2 law, 1 water, 1 fire.
		Teleport k = TELEPORTS.stream().filter(t -> t.getName().startsWith("Kourend")).findFirst().get();
		assertEquals(48, k.getMagicLevel());
		assertEquals(Map.of(ItemID.LAWRUNE, 2, ItemID.WATERRUNE, 1, ItemID.FIRERUNE, 1), k.getRunes());
	}

	@Test
	public void dungeonSpotsMapBackToTheSurface()
	{
		Location basement = spot("Slayer Tower basement", 3436, 9964);
		assertEquals(3564, Teleports.surfacePoint(basement).get()[1]);
		Location gwd = spot("God Wars", 2855, 5283);
		assertFalse("instanced areas don't map to the surface", Teleports.surfacePoint(gwd).isPresent());
	}

	@Test
	public void slayerItemWornAsGearIsNotPacked()
	{
		ItemNeed nosePeg = new ItemNeed();
		nosePeg.setName("Nose peg or Slayer helmet");
		nosePeg.setItemIds(Arrays.asList(ItemID.SLAYER_NOSEPEG, ItemID.SLAYER_HELM));
		Equipment helm = new Equipment();
		helm.setItemId(ItemID.SLAYER_HELM);
		helm.setSlot("head");
		InventoryPlan worn = InventoryPlanner.plan(request(NEAR_ARDOUGNE, stats(1, 70), Set.of(), bank())
			.loadout(melee(helm)).requiredItems(List.of(nosePeg)).build());
		assertFalse(line(worn, "Nose peg").isPresent());

		InventoryPlan notWorn = InventoryPlanner.plan(request(NEAR_ARDOUGNE, stats(1, 70), Set.of(), bank())
			.requiredItems(List.of(nosePeg)).build());
		assertTrue(line(notWorn, "Nose peg").isPresent());
	}

	private static List<ItemNeed> prayerSupplies()
	{
		ItemNeed n = new ItemNeed();
		n.setName("Prayer potions");
		n.setItemIds(List.of(ItemID._4DOSEPRAYERRESTORE));
		return List.of(n);
	}

	private static int prayerPotions(CombatStats s, Loadout l)
	{
		InventoryPlan p = InventoryPlanner.plan(request(NEAR_ARDOUGNE, s, Set.of(), bank(ItemID._4DOSEPRAYERRESTORE, 50))
			.loadout(l).supplies(prayerSupplies()).killsLeft(100).killsPerHour(200).build());
		return p.getLines().stream()
			.filter(x -> x.getLabel().endsWith("Prayer potion")).mapToInt(InventoryPlan.Line::getSlots).sum();
	}

	@Test
	public void prayerPotionCountFollowsPrayerLevelAndBonus()
	{
		// 100 kills at 200/hr is a 30 minute trip.
		int low = prayerPotions(stats(1, 43), melee());
		int high = prayerPotions(stats(1, 99), melee());
		assertTrue("more starting points and bigger doses need fewer potions: " + low + " vs " + high, high < low);

		Equipment blessing = new Equipment();
		blessing.setItemId(1);
		blessing.setSlot("neck");
		blessing.getBonuses().put("prayer", 30);
		int withBonus = prayerPotions(stats(1, 43), melee(blessing));
		assertTrue("prayer bonus slows drain: " + withBonus + " vs " + low, withBonus < low);
	}

	@Test
	public void cappedPrayerPotionsSayHowMuchOfTheTripTheyCover()
	{
		// 52 Prayer: protection plus Ultimate Strength and Incredible Reflexes is 60 points a minute.
		// Boosts on, as in the plugin, so the offensive prayer the dps maths assumes is drained too.
		CombatStats boosted = new CombatStats(80, 80, 80, 80, 1, 80, 52, 80, true, false, false, false, false, false);
		InventoryPlan p = InventoryPlanner.plan(request(NEAR_ARDOUGNE, boosted, Set.of(), bank(ItemID._4DOSEPRAYERRESTORE, 50))
			.supplies(prayerSupplies()).killsLeft(100).killsPerHour(100).build());
		InventoryPlan.Line l = p.getLines().stream().filter(x -> x.getLabel().endsWith("Prayer potion")).findFirst().get();
		assertEquals(InventoryPlanner.MAX_PRAYER_POTIONS, l.getSlots());
		// (52 + 10 potions × 4 doses × 20 points) / 60 per minute ≈ 14 of the 60 minutes.
		assertEquals("Lasts ~14 of the 60 min trip at 60 points/min; pray only when needed", l.getReason());
	}

	@Test
	public void protectionOnlyDrainsOnePointEveryThreeSeconds()
	{
		// stats with no offensive prayer: level 1 prayer unlocks none.
		InventoryPlanner.Request r = request(NEAR_ARDOUGNE, stats(1, 1), Set.of(), bank()).build();
		assertEquals(20.0, InventoryPlanner.drainPerMinute(r), 1e-9);
	}

	@Test
	public void foodFillsTheInventoryToExactly28()
	{
		InventoryPlan p = InventoryPlanner.plan(request(NEAR_ARDOUGNE, stats(60, 70), Set.of(Quest.PLAGUE_CITY.name()),
			bank(ItemID.SHARK, 100, ItemID.LAWRUNE, 50, ItemID.WATERRUNE, 50, ItemID._4DOSEPRAYERRESTORE, 50))
			.supplies(prayerSupplies()).killsLeft(150).killsPerHour(100).build());
		assertEquals(28, p.getSlotsUsed());
		InventoryPlan.Line food = p.getLines().get(p.getLines().size() - 1);
		assertTrue(food.getLabel().endsWith("Shark"));
		assertTrue(food.getSlots() >= InventoryPlanner.MIN_FOOD_SLOTS);
	}

	@Test
	public void dragonWithoutAShieldGetsAntifire()
	{
		Monster dragon = new Monster();
		dragon.setName("Black dragon");
		dragon.setDragon(true);
		ItemNeed fire = new ItemNeed();
		fire.setName("Dragonfire protection");
		InventoryPlan bow = InventoryPlanner.plan(request(NEAR_ARDOUGNE, stats(1, 70), Set.of(), bank())
			.monster(dragon).supplies(List.of(fire)).build());
		assertTrue(line(bow, "Antifire").isPresent());

		Equipment ads = new Equipment();
		ads.setItemId(ItemID.ANTIDRAGONBREATHSHIELD);
		ads.setSlot("shield");
		InventoryPlan shielded = InventoryPlanner.plan(request(NEAR_ARDOUGNE, stats(1, 70), Set.of(), bank())
			.monster(dragon).loadout(melee(ads)).supplies(List.of(fire)).build());
		assertFalse(line(shielded, "Antifire").isPresent());
	}

	@Test
	public void bundledTeleportsUseRealQuestNames()
	{
		assertFalse(TELEPORTS.isEmpty());
		for (Teleport t : TELEPORTS)
		{
			t.getQuests().forEach(Quest::valueOf); // throws if not a RuneLite Quest constant
			assertTrue(t.getName() + " lands somewhere that maps to the surface",
				Teleports.surfaceOf(t.getX(), t.getY()).isPresent());
			assertTrue(t.getName(), t.isSpell() || !t.getItemIds().isEmpty());
		}
	}
}
