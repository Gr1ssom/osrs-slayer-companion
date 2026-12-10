package com.slayercompanion.inventory;

import com.slayercompanion.gear.OwnedItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import lombok.Data;

/**
 * One teleport destination from teleports.json: a standard spellbook spell (with its runes, and the tablet that
 * casts it) or a piece of teleport jewellery (any charge of it). Coordinates, levels, runes and quests are taken from
 * the OSRS Wiki pages' edit source (TeleportLocationLine / Map templates); a landing inside a dungeon keeps its
 * dungeon coordinates and is compared through {@link Teleports#surfaceOf}.
 */
@Data
public class Teleport
{
	private String name;
	private int x;
	private int y;
	/** Magic level to cast the spell; 0 for jewellery. Tablets need no Magic level. */
	private int magicLevel;
	/** RuneLite Quest enum names that must be completed. */
	private List<String> quests = new ArrayList<>();
	/** Rune item id to runes per cast; empty for jewellery. */
	private Map<Integer, Integer> runes = new HashMap<>();
	/** Jewellery (any charge) or the spell's tablet; owning one is enough. */
	private List<Integer> itemIds = new ArrayList<>();

	public boolean isSpell()
	{
		return runes != null && !runes.isEmpty();
	}

	/** An owned tablet or piece of jewellery for this teleport, or -1. */
	public int ownedItem(OwnedItems owned)
	{
		for (int id : itemIds)
		{
			if (owned.count(id) > 0)
			{
				return id;
			}
		}
		return -1;
	}

	/**
	 * Whether the account can use it: every quest done, and either an owned tablet/jewellery piece or, for a spell,
	 * the Magic level to cast it.
	 */
	public boolean usable(int magic, Predicate<String> questDone, OwnedItems owned)
	{
		if (quests != null && !quests.stream().allMatch(questDone))
		{
			return false;
		}
		return ownedItem(owned) >= 0 || (isSpell() && magic >= magicLevel);
	}
}
