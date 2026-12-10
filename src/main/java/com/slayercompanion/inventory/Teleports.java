package com.slayercompanion.inventory;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.slayercompanion.data.Location;
import com.slayercompanion.data.WorldPointDto;
import com.slayercompanion.gear.OwnedItems;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import lombok.Value;

/** Picks the teleport that lands closest to a slayer spot, among those the account can use. */
public final class Teleports
{
	/** Farther than this (in tiles) and the teleport isn't worth suggesting for the spot. */
	static final int MAX_DISTANCE = 250;
	/** Overworld y coordinates stay below this; most dungeons sit at the surface y plus {@link #DUNGEON_OFFSET}. */
	static final int SURFACE_MAX_Y = 4160;
	static final int DUNGEON_OFFSET = 6400;

	@Value
	public static class Choice
	{
		Teleport teleport;
		/** Owned tablet or jewellery to carry; -1 means cast the spell with runes. */
		int itemId;
		int distance;
	}

	private Teleports()
	{
	}

	public static List<Teleport> load(Gson gson)
	{
		try (Reader r = new InputStreamReader(Teleports.class.getResourceAsStream("/com/slayercompanion/teleports.json"),
			StandardCharsets.UTF_8))
		{
			List<Teleport> list = gson.fromJson(r, new TypeToken<List<Teleport>>() {}.getType());
			return list == null ? Collections.emptyList() : Collections.unmodifiableList(list);
		}
		catch (java.io.IOException e)
		{
			throw new UncheckedIOException(e);
		}
	}

	/**
	 * The surface tile above a spot: the entrance if it is on the surface, else the route target, else the
	 * entrance moved up from dungeon coordinates. Empty for areas that don't map to the surface (God Wars, instances).
	 */
	public static Optional<int[]> surfacePoint(Location l)
	{
		Optional<int[]> p = surface(l.getEntrance());
		return p.isPresent() ? p : surface(l.getRoute()).or(() -> dungeonToSurface(l.getEntrance()));
	}

	private static Optional<int[]> surface(WorldPointDto p)
	{
		return p != null && p.getY() < SURFACE_MAX_Y ? Optional.of(new int[]{p.getX(), p.getY()}) : Optional.empty();
	}

	private static Optional<int[]> dungeonToSurface(WorldPointDto p)
	{
		return p == null ? Optional.empty() : surfaceOf(p.getX(), p.getY());
	}

	/**
	 * Any tile as its surface equivalent: surface tiles as they are, dungeon tiles moved down by
	 * {@link #DUNGEON_OFFSET}; empty for tiles in neither band (instances, other planes of the map).
	 */
	static Optional<int[]> surfaceOf(int x, int y)
	{
		if (y < SURFACE_MAX_Y)
		{
			return Optional.of(new int[]{x, y});
		}
		if (y >= DUNGEON_OFFSET && y - DUNGEON_OFFSET < SURFACE_MAX_Y)
		{
			return Optional.of(new int[]{x, y - DUNGEON_OFFSET});
		}
		return Optional.empty();
	}

	/**
	 * Tiles between two points when walking: diagonal steps cover both axes at once, so it's the larger of the two
	 * differences (Chebyshev distance), not the straight-line one.
	 */
	static int tiles(int x1, int y1, int x2, int y2)
	{
		return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
	}

	/** The usable teleport landing nearest the spot, within {@link #MAX_DISTANCE}; owned tablets/jewellery preferred over runes on ties. */
	public static Optional<Choice> nearest(List<Teleport> all, Location spot, int magic, Predicate<String> questDone,
		OwnedItems owned)
	{
		Optional<int[]> target = surfacePoint(spot);
		if (!target.isPresent())
		{
			return Optional.empty();
		}
		int tx = target.get()[0];
		int ty = target.get()[1];
		Choice best = null;
		for (Teleport t : all)
		{
			// Teleports into a dungeon (wiki coordinates) compare by the surface tile above them, like the spots do.
			Optional<int[]> land = surfaceOf(t.getX(), t.getY());
			if (!land.isPresent() || !t.usable(magic, questDone, owned))
			{
				continue;
			}
			int d = tiles(land.get()[0], land.get()[1], tx, ty);
			if (d > MAX_DISTANCE || (best != null && d >= best.getDistance()))
			{
				continue;
			}
			best = new Choice(t, t.ownedItem(owned), d);
		}
		return Optional.ofNullable(best);
	}
}
