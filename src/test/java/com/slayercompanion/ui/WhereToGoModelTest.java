package com.slayercompanion.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.slayercompanion.data.Location;
import com.slayercompanion.gear.Style;
import com.slayercompanion.locations.RankBy;
import com.slayercompanion.locations.RankedLocation;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;

public class WhereToGoModelTest
{
	@Test
	public void noTask()
	{
		WhereToGoModel m = WhereToGoModel.noTask();
		assertTrue(m.isNoTask());
		assertEquals("No slayer task", m.getMessage());
	}

	@Test
	public void topPickIsRecommendedWithWhyAndSelectedByDefault()
	{
		WhereToGoModel m = WhereToGoModel.build(Samples.fireGiantRanking(), null);
		WhereToGoModel.Row top = m.getRows().get(0);
		assertTrue(top.isRecommended());
		assertEquals("Safespot · Closest", top.getWhy());
		assertTrue(top.isSelected());
		assertEquals("fire-giants--waterfall-dungeon", m.getSelectedId());
		assertEquals("~1m 20s away", top.getTravel());
		assertEquals("~2m", m.getRows().get(1).getTravel());
	}

	@Test
	public void explicitSelectionWins()
	{
		WhereToGoModel m = WhereToGoModel.build(Samples.fireGiantRanking(), "fire-giants--catacombs-of-kourend");
		assertFalse(m.getRows().get(0).isSelected());
		assertTrue(m.getRows().get(1).isSelected());
		assertEquals("fire-giants--catacombs-of-kourend", m.getSelectedId());
	}

	@Test
	public void unknownSelectionFallsBackToTopPick()
	{
		assertEquals("fire-giants--waterfall-dungeon",
			WhereToGoModel.effectiveSelection(Samples.fireGiantRanking(), "gone"));
		assertNull(WhereToGoModel.effectiveSelection(Collections.emptyList(), null));
	}

	@Test
	public void noKnownSafespotTagWhereNone()
	{
		WhereToGoModel m = WhereToGoModel.build(Samples.fireGiantRanking(), null);
		List<String> top = m.getRows().get(0).getTags().stream().map(WhereToGoModel.Tag::getText).collect(Collectors.toList());
		assertEquals("Safespot", top.get(0));
		List<String> second = m.getRows().get(1).getTags().stream().map(WhereToGoModel.Tag::getText).collect(Collectors.toList());
		assertEquals("No known safespot", second.get(0));
		// The data's own "Safespot" tag is replaced by what the safespot store knows.
		assertEquals(1, second.stream().filter(t -> t.contains("afespot")).count());
		assertTrue(second.contains("Bonus drops"));
	}

	@Test
	public void barsScaleToMaxAcrossUsableRows()
	{
		WhereToGoModel m = WhereToGoModel.build(Samples.fireGiantRanking(), null);
		WhereToGoModel.Row catacombs = m.getRows().get(1);
		assertEquals(1.0, catacombs.getXpFraction(), 1e-9);
		assertEquals(1.0, catacombs.getGpFraction(), 1e-9);
		assertEquals(31.0 / 39.0, m.getRows().get(0).getXpFraction(), 1e-9);
		assertEquals("31k", m.getRows().get(0).getXpText());
		assertEquals("180k", m.getRows().get(0).getGpText());
		assertTrue(m.getNote().contains("estimates"));
	}

	@Test
	public void lockedRowIsGreyWithReason()
	{
		WhereToGoModel m = WhereToGoModel.build(Samples.fireGiantRanking(), null);
		WhereToGoModel.Row locked = m.getRows().get(3);
		assertTrue(locked.isLocked());
		assertEquals("—", locked.getTravel());
		assertEquals(Collections.singletonList("Needs boots of stone"),
			locked.getTags().stream().map(WhereToGoModel.Tag::getText).collect(Collectors.toList()));
	}

	@Test
	public void actionMessages()
	{
		assertEquals("Shortest Path plugin not installed", WhereToGoModel.takeMeThereMessage(false));
		assertNull(WhereToGoModel.takeMeThereMessage(true));
		assertEquals("Copied 3 safespots", WhereToGoModel.copiedMessage(3));
		assertEquals("Copied 1 safespot", WhereToGoModel.copiedMessage(1));
	}

	@Test
	public void emptyExportSaysHowToMarkASafespot()
	{
		assertEquals("No safespots marked yet. Shift + right-click a tile and choose 'Mark safespot' to add one.",
			WhereToGoModel.copiedMessage(0));
	}

	@Test
	public void dataTagsGetShortTextAndColour()
	{
		assertEquals(new WhereToGoModel.Tag("Multi", WhereToGoModel.TagKind.BLUE), WhereToGoModel.tag("Multi-combat"));
		assertEquals(new WhereToGoModel.Tag("Bonus drops", WhereToGoModel.TagKind.GOLD),
			WhereToGoModel.tag("Catacombs bonus drops"));
		assertEquals(new WhereToGoModel.Tag("Cannon", WhereToGoModel.TagKind.NORMAL), WhereToGoModel.tag("Cannon allowed"));
		assertEquals(WhereToGoModel.TagKind.RISK, WhereToGoModel.tag("Wilderness").getKind());
		assertEquals(new WhereToGoModel.Tag("Boss", WhereToGoModel.TagKind.BOSS), WhereToGoModel.tag("boss"));
		assertEquals(new WhereToGoModel.Tag("Single-combat", WhereToGoModel.TagKind.NORMAL),
			WhereToGoModel.tag("Single-combat"));
		assertEquals(new WhereToGoModel.Tag("Few spawns", WhereToGoModel.TagKind.NORMAL),
			WhereToGoModel.tag("Few spawns"));
	}

	@Test
	public void bossLocationsSitInTheSameListWithABossBadge()
	{
		List<com.slayercompanion.locations.RankedLocation> ranked = Arrays.asList(
			Samples.ranked(Samples.location("hellhounds--taverley-dungeon", "Taverley Dungeon",
				Arrays.asList("Single-combat", "Cannon allowed")), true, null, false, 60, 20_000, 50_000, true, "Closest"),
			Samples.ranked(Samples.location("hellhounds--kraken-cove", "Kraken Cove",
				Arrays.asList("Boss", "Single-combat")), true, null, false, 90, 40_000, 900_000, false, null),
			Samples.ranked(Samples.location("hellhounds--cerberus", "Cerberus' Lair",
				Arrays.asList("Single-combat", "Boss")), false, "Needs 91 Slayer", false, 70, 0, 0, false, null));
		WhereToGoModel m = WhereToGoModel.build(ranked, null);

		WhereToGoModel.Row normal = m.getRows().get(0);
		assertFalse(normal.isBoss());
		assertFalse(normal.getTags().contains(WhereToGoModel.BOSS));

		WhereToGoModel.Row boss = m.getRows().get(1);
		assertTrue(boss.isBoss());
		assertEquals(Arrays.asList("Boss", WhereToGoModel.NO_SAFESPOT, "Single-combat"),
			boss.getTags().stream().map(WhereToGoModel.Tag::getText).collect(Collectors.toList()));
		assertEquals(WhereToGoModel.TagKind.BOSS, boss.getTags().get(0).getKind());
		assertEquals(1.0, boss.getGpFraction(), 1e-9);

		WhereToGoModel.Row locked = m.getRows().get(2);
		assertTrue(locked.isLocked());
		assertTrue(locked.isBoss());
		assertEquals(Collections.singletonList("Needs 91 Slayer"),
			locked.getTags().stream().map(WhereToGoModel.Tag::getText).collect(Collectors.toList()));
		assertEquals(TagPill.Kind.BOSS, WhereToGoTab.pillKind(WhereToGoModel.TagKind.BOSS));
	}

	@Test
	public void headerShowsTaskAndSortOrder()
	{
		WhereToGoModel m = WhereToGoModel.build(Samples.fireGiantRanking(), null, "Fire giants",
			com.slayercompanion.gear.Style.MELEE);
		assertEquals("Fire giants", m.getTitle());
		assertEquals("Melee · sorted by travel time", m.getSubtitle());
		assertEquals("Ranged · safespots first, then travel time",
			WhereToGoModel.subtitle(com.slayercompanion.gear.Style.RANGED));
		assertNull(WhereToGoModel.build(Samples.fireGiantRanking(), null).getTitle());
	}

	@Test
	public void subtitleFollowsRankBy()
	{
		Style ranged = Style.RANGED;
		assertEquals("Ranged · sorted by fastest XP", WhereToGoModel.subtitle(ranged, RankBy.FASTEST_XP));
		assertEquals("Ranged · sorted by most profit", WhereToGoModel.subtitle(ranged, RankBy.MOST_PROFIT));
		assertEquals("Ranged · safespots first, then travel time", WhereToGoModel.subtitle(ranged, RankBy.CLOSEST));
		assertEquals("Melee · sorted by travel time", WhereToGoModel.subtitle(Style.MELEE, RankBy.CLOSEST));
		assertEquals("Sorted by fastest XP", WhereToGoModel.subtitle(null, null));

		WhereToGoModel m = WhereToGoModel.build(cannonRanking(), null, "Dagannoth", ranged, RankBy.MOST_PROFIT, true,
			"On because a cannon is in your bank");
		assertEquals("Ranged · sorted by most profit", m.getSubtitle());
		assertEquals(RankBy.MOST_PROFIT, m.getRankBy());
		assertTrue(m.isUseCannon());
		assertEquals("On because a cannon is in your bank", m.getCannonHint());
	}

	@Test
	public void cannonPillsFollowTheSwitch()
	{
		WhereToGoModel on = WhereToGoModel.build(cannonRanking(), null, "Dagannoth", Style.RANGED,
			RankBy.FASTEST_XP, true, null);
		List<String> lighthouse = texts(on.getRows().get(0));
		assertTrue(lighthouse.contains("Cannon"));
		assertTrue(lighthouse.contains("Cannon pays for itself"));
		assertFalse(lighthouse.contains("No cannon"));
		assertTrue(on.getRows().get(0).isCannonPays());
		List<String> catacombs = texts(on.getRows().get(1));
		assertTrue(catacombs.contains("No cannon"));
		assertFalse(catacombs.contains("Cannon pays for itself"));
		assertEquals(TagPill.Kind.BAD, WhereToGoTab.pillKind(WhereToGoModel.NO_CANNON.getKind()));
		assertEquals(TagPill.Kind.OK, WhereToGoTab.pillKind(WhereToGoModel.CANNON_PAYS.getKind()));
		// A cannon spot whose balls cost more than the extra loot: no "pays" pill.
		assertFalse(texts(on.getRows().get(2)).contains("Cannon pays for itself"));
		assertFalse(texts(on.getRows().get(2)).contains("No cannon"));

		WhereToGoModel off = WhereToGoModel.build(cannonRanking(false), null, "Dagannoth", Style.RANGED,
			RankBy.FASTEST_XP, false, null);
		for (WhereToGoModel.Row r : off.getRows())
		{
			assertFalse(texts(r).contains("No cannon"));
			assertFalse(texts(r).contains("Cannon pays for itself"));
			assertFalse(r.isCannonPays());
		}
	}

	@Test
	public void gpShowsProfitAfterCannonballsWhenCannoning()
	{
		WhereToGoModel m = WhereToGoModel.build(cannonRanking(), null, "Dagannoth", Style.RANGED,
			RankBy.FASTEST_XP, true, null);
		// Lighthouse: 400k loot - 160k balls; Catacombs: plain loot; Jormungand: 100k loot - 140k balls.
		assertEquals("240k", m.getRows().get(0).getGpText());
		assertEquals("300k", m.getRows().get(1).getGpText());
		assertEquals("-40k", m.getRows().get(2).getGpText());
		assertEquals(240.0 / 300.0, m.getRows().get(0).getGpFraction(), 1e-9);
		assertEquals(1.0, m.getRows().get(1).getGpFraction(), 1e-9);
		assertEquals(0.0, m.getRows().get(2).getGpFraction(), 1e-9);
		assertEquals("About twice as fast.", m.getRows().get(0).getTradeoff());
		assertTrue(m.getNote().contains("profit after cannonballs"));
	}

	private static List<String> texts(WhereToGoModel.Row r)
	{
		return r.getTags().stream().map(WhereToGoModel.Tag::getText).collect(Collectors.toList());
	}

	private static List<RankedLocation> cannonRanking()
	{
		return cannonRanking(true);
	}

	/** Lighthouse (cannon pays), Catacombs (no cannon allowed), Jormungand (cannon costs more than it earns). */
	private static List<RankedLocation> cannonRanking(boolean on)
	{
		RankedLocation lighthouse = cannonSpot("dagannoth--lighthouse-dungeon", "Lighthouse Dungeon", true, on,
			60_000, 400_000, 160_000, 200_000, true);
		lighthouse.setTradeoff("About twice as fast.");
		RankedLocation catacombs = Samples.ranked(Samples.location("dagannoth--catacombs-of-kourend",
			"Catacombs of Kourend", Arrays.asList("Multi-combat", "Catacombs bonus drops")),
			true, null, true, 150, 32_000, 300_000, false, null);
		catacombs.setProfitPerHour(300_000);
		RankedLocation jormungand = cannonSpot("dagannoth--jormungand-s-prison", "Jormungand's Prison", false, on,
			50_000, 100_000, 140_000, 60_000, false);
		return Arrays.asList(lighthouse, catacombs, jormungand);
	}

	private static RankedLocation cannonSpot(String id, String name, boolean recommended, boolean on, double xp,
		double loot, double balls, double plainProfit, boolean pays)
	{
		Location l = Samples.location(id, name, Arrays.asList("Multi-combat", Location.CANNON_TAG));
		l.setCannonSpeedFactor(2.0);
		RankedLocation r = Samples.ranked(l, true, null, false, 100, xp, loot, recommended,
			recommended ? "Fastest with your cannon" : null);
		r.setUsesCannon(on);
		r.setCannonCostPerHour(on ? balls : 0);
		r.setProfitPerHour(on ? loot - balls : loot);
		r.setNoCannonProfitPerHour(plainProfit);
		r.setCannonPaysForItself(on && pays);
		return r;
	}
}
