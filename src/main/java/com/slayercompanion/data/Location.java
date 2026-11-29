package com.slayercompanion.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class Location
{
	public static final String BOSS_TAG = "Boss";
	/** At most 5 spawns of the task monster here (wiki spawn map), so you wait on respawns. */
	public static final String FEW_SPAWNS_TAG = "Few spawns";
	public static final String CANNON_TAG = "Cannon allowed";

	private String id;
	private String name;
	private String taskId;
	private int monsterId;
	private WorldPointDto entrance;
	/** Where "Take me there" sends Shortest Path when it can't reach the entrance; see tools/route_targets.py. */
	private WorldPointDto route;
	private List<String> tags = new ArrayList<>();
	private Map<String, Integer> skillReqs = new HashMap<>();
	/** Alternatives: any one of these skill levels is enough (Wilderness GWD: 60 Agility or 60 Strength). */
	private Map<String, Integer> anySkillReqs = new HashMap<>();
	/** RuneLite Quest enum names. */
	private List<String> questReqs = new ArrayList<>();
	private List<ItemNeed> itemReqs = new ArrayList<>();
	private double overheadSeconds;
	/** Kill-rate multiplier without a cannon; above 1.0 is the multi-combat bonus (bursting, chinning). */
	private double killSpeedFactor;
	/**
	 * Kill-rate multiplier when using a dwarf multicannon here (replaces killSpeedFactor, not on top of it).
	 * 0 (absent) means no cannon is possible. See tools/CANNON_NOTES.md.
	 */
	private double cannonSpeedFactor;
	/** Typical cannonballs fired per hour with a cannon here; 0 when no cannon. */
	private double cannonballsPerHour;
	private double bonusGpPerKill;

	/** Tagged "Wilderness" in the wiki data: blighted food and supplies work here. */
	public boolean isWilderness()
	{
		return tags.stream().anyMatch("Wilderness"::equalsIgnoreCase);
	}

	/** Tagged "Boss": a boss or boss-like variant that counts for the task, ranked alongside normal spots. */
	public boolean isBoss()
	{
		return tags.stream().anyMatch(BOSS_TAG::equalsIgnoreCase);
	}

	/** Tagged "Few spawns": kill rate is capped by respawn time, not by how fast you kill. */
	public boolean isFewSpawns()
	{
		return tags.stream().anyMatch(FEW_SPAWNS_TAG::equalsIgnoreCase);
	}

	/** Tagged "Multi-combat": several monsters can attack at once, so a cannon hits all of them. */
	public boolean isMultiCombat()
	{
		return tags.stream().anyMatch("Multi-combat"::equalsIgnoreCase);
	}

	/** Tagged "Safespot": the wiki lists a spot to range or mage from without being hit. */
	public boolean hasSafespotTag()
	{
		return tags.stream().anyMatch("Safespot"::equalsIgnoreCase);
	}

	/** Tagged "Cannon allowed" and has a cannon kill-speed figure. */
	public boolean isCannonAllowed()
	{
		return cannonSpeedFactor > 0 && tags.stream().anyMatch(CANNON_TAG::equalsIgnoreCase);
	}

	public WorldPointDto routeTarget()
	{
		return route != null ? route : entrance;
	}
}
