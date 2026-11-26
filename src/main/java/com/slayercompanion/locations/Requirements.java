package com.slayercompanion.locations;

import com.slayercompanion.data.ItemNeed;
import com.slayercompanion.data.Location;
import com.slayercompanion.gear.OwnedItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Works out why a location can't be used yet, for {@link LocationRanker#rank}. */
public final class Requirements
{
	private Requirements()
	{
	}

	/**
	 * @param skillLevel lowercase skill name (as in locations.json) to the player's level; negative when unknown
	 * @param questDone  RuneLite Quest enum name to whether it is finished
	 * @param questName  RuneLite Quest enum name to its display name
	 * @return the first unmet requirement, or empty when the location is usable
	 */
	public static Optional<String> lockReason(Location l, ToIntFunction<String> skillLevel, Predicate<String> questDone,
		Function<String, String> questName, OwnedItems owned)
	{
		for (Map.Entry<String, Integer> req : l.getSkillReqs().entrySet())
		{
			int level = skillLevel.applyAsInt(req.getKey());
			if (level >= 0 && level < req.getValue())
			{
				return Optional.of("Needs " + req.getValue() + " " + skillName(req.getKey()));
			}
		}
		Optional<String> any = anySkillReason(l.getAnySkillReqs(), skillLevel);
		if (any.isPresent())
		{
			return any;
		}
		for (String quest : l.getQuestReqs())
		{
			if (!questDone.test(quest))
			{
				return Optional.of("Needs " + questName.apply(quest));
			}
		}
		for (ItemNeed need : l.getItemReqs())
		{
			if (need.getItemIds().stream().noneMatch(id -> owned.count(id) > 0))
			{
				return Optional.of("Needs " + need.getName());
			}
		}
		return Optional.empty();
	}

	/** Locked only when every alternative is known to be short ("Needs 60 Agility or 60 Strength"). */
	private static Optional<String> anySkillReason(Map<String, Integer> any, ToIntFunction<String> skillLevel)
	{
		if (any == null || any.isEmpty())
		{
			return Optional.empty();
		}
		List<String> needs = new ArrayList<>();
		for (Map.Entry<String, Integer> req : new TreeMap<>(any).entrySet())
		{
			int level = skillLevel.applyAsInt(req.getKey());
			if (level < 0 || level >= req.getValue())
			{
				return Optional.empty();
			}
			needs.add(req.getValue() + " " + skillName(req.getKey()));
		}
		return Optional.of("Needs " + String.join(" or ", needs));
	}

	private static String skillName(String key)
	{
		return key.isEmpty() ? key : Character.toUpperCase(key.charAt(0)) + key.substring(1);
	}
}
