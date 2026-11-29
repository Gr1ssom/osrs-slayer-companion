package com.slayercompanion;

import com.slayercompanion.locations.RankBy;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Units;

@ConfigGroup(SlayerCompanionConfig.GROUP)
public interface SlayerCompanionConfig extends Config
{
	String GROUP = "slayercompanion";
	String MIN_LOOT_VALUE_KEY = "minLootValue";
	String SHOW_OVERLAY_KEY = "showTaskOverlay";

	/** Per-account (RS profile) keys, written with ConfigManager.setRSProfileConfiguration. */
	String OWNED_ITEMS_KEY = "ownedItems";
	String SAFESPOTS_KEY = "safespots";
	/** "{task name}\t{initial amount}" so "of 142" survives a restart mid-task. */
	String INITIAL_AMOUNT_KEY = "initialAmount";
	/** "Use my cannon" switch: AUTO, ON or OFF (CannonSetting.Choice name). */
	String CANNON_CHOICE_KEY = "cannonChoice";
	/** Last known cannon ownership (CannonOwnership.Source name), so AUTO works before the bank is opened. */
	String CANNON_OWNED_KEY = "cannonOwned";
	/** Where to go "Rank by" dropdown (RankBy name); set from the panel, so hidden here. */
	String RANK_BY_KEY = "rankBy";

	@ConfigItem(
		keyName = MIN_LOOT_VALUE_KEY,
		name = "Minimum loot value",
		description = "Drops that don't stack only count toward GP/hr if each one is worth at least this much."
			+ " Stackable drops always count.",
		position = 1
	)
	@Units(" gp")
	default int minLootValue()
	{
		return 1000;
	}

	@ConfigItem(
		keyName = RANK_BY_KEY,
		name = "Rank by",
		description = "How Where to go picks the best spot. Changed from the panel.",
		hidden = true
	)
	default RankBy rankBy()
	{
		return RankBy.FASTEST_XP;
	}

	@ConfigItem(
		keyName = SHOW_OVERLAY_KEY,
		name = "Show task overlay",
		description = "A small ring on the game screen with kills left, time left and kills per hour,"
			+ " for when the sidebar is closed. Drag it anywhere like other overlays.",
		position = 2
	)
	default boolean showTaskOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "taskOverlayWarnings",
		name = "Overlay supply warnings",
		description = "Show a warning under the task overlay when food, prayer, cannonballs or a finishing item"
			+ " won't last until the task ends.",
		position = 3
	)
	default boolean taskOverlayWarnings()
	{
		return true;
	}
}
