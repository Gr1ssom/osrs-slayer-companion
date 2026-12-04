package com.slayercompanion.gear;

import com.slayercompanion.data.Equipment;
import com.slayercompanion.data.Monster;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.runelite.api.gameval.ItemID;

/**
 * Dragonfire protection: which monsters breathe it, and which items block it. One list for the Prep tab's
 * "Dragonfire protection" line and the gear optimizer's shield choice.
 */
public final class Dragonfire
{
	public static final String NEED_NAME = "Dragonfire protection";

	/** Shields that block dragonfire, best first. */
	public static final List<Integer> SHIELDS = Collections.unmodifiableList(Arrays.asList(
		ItemID.DRAGONFIRE_WARD, ItemID.DRAGONFIRE_WARD_UNCHARGED,
		ItemID.DRAGONFIRE_SHIELD, ItemID.DRAGONFIRE_SHIELD_UNCHARGED,
		ItemID.WYVERN_SHIELD, ItemID.WYVERN_SHIELD_UNCHARGED,
		ItemID.ANTIDRAGONBREATHSHIELD));

	/** Super antifire and extended super antifire (with mixes): these block dragonfire fully, no shield needed. */
	public static final List<Integer> SUPER_ANTIFIRES = Collections.unmodifiableList(Arrays.asList(
		ItemID._4DOSE3ANTIDRAGON, ItemID._3DOSE3ANTIDRAGON, ItemID._2DOSE3ANTIDRAGON, ItemID._1DOSE3ANTIDRAGON,
		ItemID.BRUTAL_2DOSE3ANTIDRAGON, ItemID.BRUTAL_1DOSE3ANTIDRAGON,
		ItemID._4DOSE4ANTIDRAGON, ItemID._3DOSE4ANTIDRAGON, ItemID._2DOSE4ANTIDRAGON, ItemID._1DOSE4ANTIDRAGON,
		ItemID.BRUTAL_2DOSE4ANTIDRAGON, ItemID.BRUTAL_1DOSE4ANTIDRAGON));

	/** Antifire and extended antifire (with mixes): partial protection, still wants a shield. */
	private static final List<Integer> ANTIFIRES = Arrays.asList(
		ItemID._4DOSE1ANTIDRAGON, ItemID._3DOSE1ANTIDRAGON, ItemID._2DOSE1ANTIDRAGON, ItemID._1DOSE1ANTIDRAGON,
		ItemID.BRUTAL_2DOSE1ANTIDRAGON, ItemID.BRUTAL_1DOSE1ANTIDRAGON,
		ItemID._4DOSE2ANTIDRAGON, ItemID._3DOSE2ANTIDRAGON, ItemID._2DOSE2ANTIDRAGON, ItemID._1DOSE2ANTIDRAGON,
		ItemID.BRUTAL_2DOSE2ANTIDRAGON, ItemID.BRUTAL_1DOSE2ANTIDRAGON);

	/** Everything that satisfies the Prep line: shields first, then every antifire. */
	public static final List<Integer> ALL;

	static
	{
		List<Integer> all = new ArrayList<>(SHIELDS);
		all.addAll(SUPER_ANTIFIRES);
		all.addAll(ANTIFIRES);
		ALL = Collections.unmodifiableList(all);
	}

	/**
	 * The anti-dragon shield has no attack bonuses, so the generated equipment data leaves it out; the optimizer
	 * uses this when the catalogue has no entry for it.
	 */
	static final Equipment ANTI_DRAGON_SHIELD = new Equipment();

	static
	{
		ANTI_DRAGON_SHIELD.setItemId(ItemID.ANTIDRAGONBREATHSHIELD);
		ANTI_DRAGON_SHIELD.setName("Anti-dragon shield");
		ANTI_DRAGON_SHIELD.setSlot("shield");
		ANTI_DRAGON_SHIELD.setCategory("");
	}

	/** Dragon-flagged monsters that don't breathe dragonfire (wyverns breathe icy breath, handled by task data). */
	private static final String[] NO_DRAGONFIRE = {"hydra", "drake", "wyrm", "wyvern", "baby "};

	private Dragonfire()
	{
	}

	/** True for dragons that breathe dragonfire (blue, black, metal dragons, KBD, Vorkath...). */
	public static boolean breathes(Monster m)
	{
		if (m == null || !m.isDragon())
		{
			return false;
		}
		String n = m.getName() == null ? "" : m.getName().toLowerCase(Locale.ROOT);
		for (String s : NO_DRAGONFIRE)
		{
			if (n.contains(s))
			{
				return false;
			}
		}
		return true;
	}

	/** The player has a super antifire, which blocks dragonfire without a shield. */
	public static boolean hasSuperAntifire(OwnedItems owned)
	{
		for (int id : SUPER_ANTIFIRES)
		{
			if (owned.count(id) > 0)
			{
				return true;
			}
		}
		return false;
	}

	/** The gear must hold a dragonfire shield: the monster breathes dragonfire and no super antifire is owned. */
	public static boolean needsShield(Monster m, OwnedItems owned)
	{
		return breathes(m) && !hasSuperAntifire(owned);
	}

	/** Whether the task data names this need ("dragonfire protection", any case). */
	public static boolean isNeed(String name)
	{
		return name != null && name.trim().equalsIgnoreCase(NEED_NAME);
	}
}
