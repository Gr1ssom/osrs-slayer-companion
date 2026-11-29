package com.slayercompanion.locations;

import com.slayercompanion.data.Location;
import com.slayercompanion.data.WorldPointDto;
import com.slayercompanion.gear.Style;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;
import net.runelite.api.coords.WorldPoint;

public final class LocationRanker
{
	static final double SECONDS_PER_TILE = 0.3;
	static final double FAR_TRAVEL_SECONDS = 120;
	static final double PLANE_CHANGE_SECONDS = 30;
	/** Underground areas mostly sit 6400 tiles north of the overworld spot they lie under. */
	static final int UNDERGROUND_Y_OFFSET = 6400;
	static final String KONAR_REASON = "Not your Konar location";

	private LocationRanker()
	{
	}

	/** Two spots within this share of the chosen measure count as a near tie (see {@link #byMeasure}). */
	static final double NEAR_TIE = 0.10;

	/**
	 * Ranks by travel time ({@link RankBy#CLOSEST}) with no cannon.
	 *
	 * @param lockReason empty when the location is usable, otherwise the first unmet requirement
	 *                   (e.g. "Needs boots of stone").
	 */
	public static List<RankedLocation> rank(List<Location> locations, Style style, WorldPoint player,
		Function<Location, Optional<String>> lockReason, Optional<String> konarLocation,
		Function<Location, Boolean> hasSafespot, ToDoubleFunction<Location> xpHr, ToDoubleFunction<Location> gpHr)
	{
		return rank(locations, style, player, lockReason, konarLocation, hasSafespot, xpHr, gpHr,
			l -> OptionalDouble.empty());
	}

	/** @param routedSeconds Shortest Path's route time per location; the straight-line estimate is used where empty */
	public static List<RankedLocation> rank(List<Location> locations, Style style, WorldPoint player,
		Function<Location, Optional<String>> lockReason, Optional<String> konarLocation,
		Function<Location, Boolean> hasSafespot, ToDoubleFunction<Location> xpHr, ToDoubleFunction<Location> gpHr,
		Function<Location, OptionalDouble> routedSeconds)
	{
		return rank(locations, style, player, lockReason, konarLocation, hasSafespot, routedSeconds,
			RankBy.CLOSEST, false, 0, (l, cannon) -> xpHr.applyAsDouble(l), (l, cannon) -> gpHr.applyAsDouble(l));
	}

	/**
	 * Order: usable spots first; usable Wilderness spots below every usable safe one; then by the chosen measure
	 * (see {@link #byMeasure}), or for {@link RankBy#CLOSEST} safespot first (ranged/magic) then travel time.
	 * Locked spots go last in the CLOSEST order. Konar's assignment locks every other spot.
	 *
	 * @param useCannon       the "Use my cannon" switch; only counts at spots where a cannon is allowed
	 * @param cannonballPrice GP per steel cannonball
	 * @param xpHr            XP/hr at a spot, with (true) or without (false) a cannon
	 * @param gpHr            loot GP/hr at a spot (before cannonballs), with or without a cannon
	 */
	public static List<RankedLocation> rank(List<Location> locations, Style style, WorldPoint player,
		Function<Location, Optional<String>> lockReason, Optional<String> konarLocation,
		Function<Location, Boolean> hasSafespot, Function<Location, OptionalDouble> routedSeconds,
		RankBy rankBy, boolean useCannon, double cannonballPrice,
		ToDoubleBiFunction<Location, Boolean> xpHr, ToDoubleBiFunction<Location, Boolean> gpHr)
	{
		RankBy by = rankBy == null ? RankBy.FASTEST_XP : rankBy;
		boolean konarActive = konarLocation.isPresent() && locations.stream().anyMatch(l -> matchesKonar(l, konarLocation.get()));
		boolean safespotMatters = style != Style.MELEE;

		List<RankedLocation> safe = new ArrayList<>();
		List<RankedLocation> wild = new ArrayList<>();
		List<RankedLocation> locked = new ArrayList<>();
		for (Location l : locations)
		{
			RankedLocation r = new RankedLocation();
			r.setLocation(l);
			Optional<String> reason = konarActive && !matchesKonar(l, konarLocation.get())
				? Optional.of(KONAR_REASON)
				: lockReason.apply(l);
			r.setUsable(!reason.isPresent());
			r.setLockedReason(reason.orElse(null));
			r.setHasSafespot(Boolean.TRUE.equals(hasSafespot.apply(l)));
			OptionalDouble routed = routedSeconds.apply(l);
			r.setTravelRouted(routed.isPresent());
			r.setTravelSeconds(routed.isPresent() ? routed.getAsDouble() : travelSeconds(player, l.getEntrance()));
			rates(r, useCannon, cannonballPrice, xpHr, gpHr);
			if (!r.isUsable())
			{
				locked.add(r);
			}
			// Usable Wilderness spots sink below every usable safe one: never the Best pick on an ordinary task
			// unless nothing else is usable (Konar's Wilderness assignment locks the rest, so it still wins).
			else if (l.isWilderness())
			{
				wild.add(r);
			}
			else
			{
				safe.add(r);
			}
		}

		Comparator<RankedLocation> closest = closestOrder(safespotMatters);
		locked.sort(closest);
		List<RankedLocation> out = new ArrayList<>();
		if (by == RankBy.CLOSEST)
		{
			safe.sort(closest);
			wild.sort(closest);
			out.addAll(safe);
			out.addAll(wild);
		}
		else
		{
			out.addAll(byMeasure(safe, by, safespotMatters));
			out.addAll(byMeasure(wild, by, safespotMatters));
		}
		out.addAll(locked);

		if (!out.isEmpty() && out.get(0).isUsable())
		{
			RankedLocation top = out.get(0);
			top.setRecommended(true);
			top.setWhy(why(top, out, by, safespotMatters));
		}
		tradeoffs(out);
		return out;
	}

	private static void rates(RankedLocation r, boolean useCannon, double ballPrice,
		ToDoubleBiFunction<Location, Boolean> xpHr, ToDoubleBiFunction<Location, Boolean> gpHr)
	{
		Location l = r.getLocation();
		boolean cannon = Estimates.usesCannon(l, useCannon);
		double plainXp = xpHr.applyAsDouble(l, false);
		double plainGp = gpHr.applyAsDouble(l, false);
		double xp = cannon ? xpHr.applyAsDouble(l, true) : plainXp;
		double gp = cannon ? gpHr.applyAsDouble(l, true) : plainGp;
		double cost = Estimates.cannonballCostPerHour(l, cannon, ballPrice);
		r.setUsesCannon(cannon);
		r.setXpPerHour(xp);
		r.setGpPerHour(gp);
		r.setCannonCostPerHour(cost);
		r.setProfitPerHour(gp - cost);
		r.setNoCannonXpPerHour(plainXp);
		r.setNoCannonProfitPerHour(plainGp);
		r.setCannonPaysForItself(cannon && gp - cost >= plainGp);
	}

	private static Comparator<RankedLocation> closestOrder(boolean safespotMatters)
	{
		Comparator<RankedLocation> order = Comparator.comparing(r -> false);
		if (safespotMatters)
		{
			order = order.thenComparing(r -> !r.isHasSafespot());
		}
		return order.thenComparingDouble(RankedLocation::getTravelSeconds);
	}

	static double measure(RankedLocation r, RankBy by)
	{
		return by == RankBy.MOST_PROFIT ? r.getProfitPerHour() : r.getXpPerHour();
	}

	/**
	 * Best of the rest, one place at a time: among the remaining spots, the "band" is every spot within 10% of
	 * the top measure (XP/hr or profit/hr). From the band, ranged/magic take a spot with a known safespot first;
	 * then the higher XP/hr wins (the near-tie rule: about as good on the chosen measure, so the faster one);
	 * then the shorter trip. Picking from a band each round, rather than sorting with a "within 10%" comparator,
	 * keeps the order well defined (a fuzzy comparator is not transitive).
	 */
	static List<RankedLocation> byMeasure(List<RankedLocation> spots, RankBy by, boolean safespotMatters)
	{
		List<RankedLocation> remaining = new ArrayList<>(spots);
		remaining.sort(closestOrder(safespotMatters));
		Comparator<RankedLocation> inBand = Comparator.comparing((RankedLocation r) -> false);
		if (safespotMatters)
		{
			inBand = inBand.thenComparing(r -> !r.isHasSafespot());
		}
		inBand = inBand.thenComparing(Comparator.comparingDouble(RankedLocation::getXpPerHour).reversed())
			.thenComparingDouble(RankedLocation::getTravelSeconds);

		List<RankedLocation> out = new ArrayList<>();
		while (!remaining.isEmpty())
		{
			double top = remaining.stream().mapToDouble(r -> measure(r, by)).max().getAsDouble();
			double floor = top - Math.abs(top) * NEAR_TIE - 1e-9;
			RankedLocation pick = remaining.stream().filter(r -> measure(r, by) >= floor).min(inBand).get();
			out.add(pick);
			remaining.remove(pick);
		}
		return out;
	}

	private static String why(RankedLocation top, List<RankedLocation> ranked, RankBy by, boolean safespotMatters)
	{
		List<RankedLocation> others = new ArrayList<>();
		for (RankedLocation r : ranked)
		{
			if (r != top && r.isUsable())
			{
				others.add(r);
			}
		}
		// Fastest / most profit among spots on the same side of the Wilderness line: Wilderness spots are
		// deliberately ranked below safe ones, so a faster one there doesn't stop the pick being "Fastest".
		List<RankedLocation> rivals = new ArrayList<>();
		for (RankedLocation r : others)
		{
			if (r.getLocation().isWilderness() == top.getLocation().isWilderness())
			{
				rivals.add(r);
			}
		}
		List<String> reasons = new ArrayList<>();
		switch (by)
		{
			case FASTEST_XP:
			{
				boolean fastest = rivals.stream().allMatch(r -> top.getXpPerHour() >= r.getXpPerHour());
				reasons.add(!fastest ? "Nearly fastest" : top.isUsesCannon() ? "Fastest with your cannon" : "Fastest");
				break;
			}
			case MOST_PROFIT:
			{
				boolean most = rivals.stream().allMatch(r -> top.getProfitPerHour() >= r.getProfitPerHour());
				boolean faster = rivals.stream().filter(r -> r.getProfitPerHour() > top.getProfitPerHour())
					.allMatch(r -> top.getXpPerHour() > r.getXpPerHour());
				reasons.add(most ? "Most profit" : faster ? "Faster, similar profit" : "Similar profit");
				break;
			}
			default:
				break;
		}
		if (safespotMatters && top.isHasSafespot())
		{
			reasons.add("Safespot");
		}
		if (by == RankBy.CLOSEST && others.stream().allMatch(r -> top.getTravelSeconds() < r.getTravelSeconds()))
		{
			reasons.add("Closest");
		}
		return reasons.isEmpty() ? "Best available" : String.join(" · ", reasons);
	}

	/** Each usable spot against the Best pick; the Best pick against the runner-up. */
	private static void tradeoffs(List<RankedLocation> ranked)
	{
		List<RankedLocation> usable = new ArrayList<>();
		for (RankedLocation r : ranked)
		{
			if (r.isUsable())
			{
				usable.add(r);
			}
		}
		if (usable.size() < 2)
		{
			return;
		}
		double mostProfit = usable.stream().mapToDouble(RankedLocation::getProfitPerHour).max().getAsDouble();
		RankedLocation best = usable.get(0);
		best.setTradeoff(Tradeoff.forBest(best, usable.get(1)));
		for (RankedLocation r : usable.subList(1, usable.size()))
		{
			boolean makesMost = r.getProfitPerHour() > 0 && r.getProfitPerHour() >= mostProfit;
			r.setTradeoff(Tradeoff.forOther(r, best, makesMost));
		}
	}

	/**
	 * Coarse estimate: Chebyshev distance between overworld-equivalent points x 0.3 s, plus a fixed
	 * penalty when the level differs (another plane, or going above/below ground). The player point
	 * is expected in template space already (WorldPoint.fromLocalInstance), so instances are handled.
	 */
	static double travelSeconds(WorldPoint player, WorldPointDto entrance)
	{
		if (entrance == null)
		{
			return FAR_TRAVEL_SECONDS;
		}
		boolean playerUnder = isUnderground(player.getY());
		boolean entranceUnder = isUnderground(entrance.getY());
		int dx = Math.abs(player.getX() - entrance.getX());
		int dy = Math.abs(overworldY(player.getY()) - overworldY(entrance.getY()));
		double seconds = Math.max(dx, dy) * SECONDS_PER_TILE;
		if (player.getPlane() != entrance.getPlane() || playerUnder != entranceUnder)
		{
			seconds += PLANE_CHANGE_SECONDS;
		}
		return seconds;
	}

	private static boolean isUnderground(int y)
	{
		return y >= UNDERGROUND_Y_OFFSET;
	}

	private static int overworldY(int y)
	{
		return isUnderground(y) ? y - UNDERGROUND_Y_OFFSET : y;
	}

	private static boolean matchesKonar(Location l, String konar)
	{
		if (l.getName() == null)
		{
			return false;
		}
		String a = l.getName().toLowerCase(Locale.ROOT);
		String b = konar.toLowerCase(Locale.ROOT);
		return a.contains(b) || b.contains(a);
	}
}
