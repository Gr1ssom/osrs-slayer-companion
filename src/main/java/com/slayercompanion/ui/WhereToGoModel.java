package com.slayercompanion.ui;

import com.slayercompanion.data.Location;
import com.slayercompanion.gear.Style;
import com.slayercompanion.locations.RankedLocation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.Value;

/** What the Where to go tab shows: ranked locations with estimated XP/GP bars. */
@Value
public class WhereToGoModel
{
	static final String NO_SAFESPOT = "No known safespot";
	private static final String DATA_SAFESPOT_TAG = "Safespot";
	static final Tag BOSS = new Tag("Boss", TagKind.BOSS);

	public enum TagKind
	{
		NORMAL, SAFE, NO_SAFE, BLUE, GOLD, RISK, LOCK, BOSS
	}

	@Value
	public static class Tag
	{
		String text;
		TagKind kind;
	}

	@Value
	public static class Row
	{
		String locationId;
		String name;
		String travel;
		List<Tag> tags;
		String xpText;
		String gpText;
		double xpFraction;
		double gpFraction;
		boolean recommended;
		String why;
		boolean locked;
		boolean selected;
		/** Boss-tagged location; usable rows also carry a "Boss" tag first, locked rows show it by the name. */
		boolean boss;
	}

	boolean noTask;
	String message;
	/** Task name for the header ("Fire giants"); null hides the header. */
	String title;
	/** "Melee · sorted by travel time". */
	String subtitle;
	List<Row> rows;
	String selectedId;
	String note;

	public static WhereToGoModel noTask()
	{
		return new WhereToGoModel(true, PrepModel.NO_TASK, null, null, Collections.emptyList(), null, null);
	}

	/** Header subtitle: the combat style and how the list is ordered (mirrors LocationRanker). */
	public static String subtitle(Style style)
	{
		if (style == null)
		{
			return "Sorted by travel time";
		}
		String name = style.name().charAt(0) + style.name().substring(1).toLowerCase();
		return name + (style == Style.MELEE ? " · sorted by travel time" : " · safespots first, then travel time");
	}

	public static String takeMeThereMessage(boolean routed)
	{
		return routed ? null : "Shortest Path plugin not installed";
	}

	public static final String NO_SAFESPOTS_MESSAGE =
		"No safespots marked yet. Shift + right-click a tile and choose 'Mark safespot' to add one.";

	/** Export result; with nothing to export, says how to mark a spot instead. */
	public static String copiedMessage(int count)
	{
		if (count <= 0)
		{
			return NO_SAFESPOTS_MESSAGE;
		}
		return "Copied " + count + (count == 1 ? " safespot" : " safespots");
	}

	/** The preferred id if it is one of the rows, otherwise the recommended (top) row; null when there are none. */
	public static String effectiveSelection(List<RankedLocation> ranked, String preferredId)
	{
		for (RankedLocation r : ranked)
		{
			if (Objects.equals(r.getLocation().getId(), preferredId))
			{
				return preferredId;
			}
		}
		return ranked.isEmpty() ? null : ranked.get(0).getLocation().getId();
	}

	public static WhereToGoModel build(List<RankedLocation> ranked, String preferredId)
	{
		return build(ranked, preferredId, null, null);
	}

	/** @param taskName shown as the header title (null for no header); style picks the subtitle. */
	public static WhereToGoModel build(List<RankedLocation> ranked, String preferredId, String taskName, Style style)
	{
		String selected = effectiveSelection(ranked, preferredId);
		double maxXp = 0;
		double maxGp = 0;
		for (RankedLocation r : ranked)
		{
			if (r.isUsable())
			{
				maxXp = Math.max(maxXp, r.getXpPerHour());
				maxGp = Math.max(maxGp, r.getGpPerHour());
			}
		}

		List<Row> rows = new ArrayList<>();
		for (RankedLocation r : ranked)
		{
			String id = r.getLocation().getId();
			boolean isSelected = Objects.equals(id, selected);
			if (!r.isUsable())
			{
				rows.add(new Row(id, r.getLocation().getName(), "—",
					Collections.singletonList(new Tag(r.getLockedReason(), TagKind.LOCK)),
					null, null, 0, 0, false, null, true, isSelected, r.getLocation().isBoss()));
				continue;
			}
			rows.add(new Row(id, r.getLocation().getName(),
				Format.travel(r.getTravelSeconds()) + (r.isRecommended() ? " away" : ""),
				tags(r), Format.compact(r.getXpPerHour()), Format.compact(r.getGpPerHour()),
				maxXp > 0 ? r.getXpPerHour() / maxXp : 0, maxGp > 0 ? r.getGpPerHour() / maxGp : 0,
				r.isRecommended(), r.isRecommended() ? r.getWhy() : null, false, isSelected, r.getLocation().isBoss()));
		}
		return new WhereToGoModel(false, null, taskName, taskName == null ? null : subtitle(style), rows, selected,
			"XP/hr and GP/hr are estimates");
	}

	private static List<Tag> tags(RankedLocation r)
	{
		List<Tag> out = new ArrayList<>();
		if (r.getLocation().isBoss())
		{
			out.add(BOSS);
		}
		out.add(r.isHasSafespot() ? new Tag("Safespot", TagKind.SAFE) : new Tag(NO_SAFESPOT, TagKind.NO_SAFE));
		for (String t : r.getLocation().getTags())
		{
			if (Location.BOSS_TAG.equalsIgnoreCase(t))
			{
				// Already shown first.
				continue;
			}
			if (DATA_SAFESPOT_TAG.equalsIgnoreCase(t))
			{
				// Whether we can show a spot comes from the safespot store, not the wiki tag.
				continue;
			}
			out.add(tag(t));
		}
		return out;
	}

	/** A data tag with its short display text and colour ("Multi-combat" -> blue "Multi"). */
	static Tag tag(String t)
	{
		if (Location.BOSS_TAG.equalsIgnoreCase(t))
		{
			return BOSS;
		}
		if ("Multi-combat".equalsIgnoreCase(t))
		{
			return new Tag("Multi", TagKind.BLUE);
		}
		if (t.startsWith("Catacombs"))
		{
			return new Tag("Bonus drops", TagKind.GOLD);
		}
		if ("Cannon allowed".equalsIgnoreCase(t))
		{
			return new Tag("Cannon", TagKind.NORMAL);
		}
		if (Location.FEW_SPAWNS_TAG.equalsIgnoreCase(t))
		{
			return new Tag(Location.FEW_SPAWNS_TAG, TagKind.NORMAL);
		}
		if ("Wilderness".equalsIgnoreCase(t))
		{
			return new Tag(t, TagKind.RISK);
		}
		return new Tag(t, TagKind.NORMAL);
	}
}
