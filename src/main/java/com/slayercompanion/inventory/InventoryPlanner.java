package com.slayercompanion.inventory;

import com.slayercompanion.data.Equipment;
import com.slayercompanion.data.ItemNeed;
import com.slayercompanion.data.Location;
import com.slayercompanion.data.Monster;
import com.slayercompanion.gear.Boosts;
import com.slayercompanion.gear.CombatStats;
import com.slayercompanion.gear.Dragonfire;
import com.slayercompanion.gear.Loadout;
import com.slayercompanion.gear.OwnedItems;
import com.slayercompanion.gear.Style;
import com.slayercompanion.session.CannonOwnership;
import com.slayercompanion.session.FoodItems;
import com.slayercompanion.session.PrayerRunway;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import lombok.Builder;
import lombok.NonNull;
import lombok.Value;
import net.runelite.api.gameval.ItemID;

/**
 * Suggests what to carry for a task, from the account's levels, completed quests, gear and bank. Plain Java so it
 * is unit-testable; the plugin gathers the inputs on the client thread.
 * <p>
 * Order: teleport to the spot, slayer items the gear doesn't cover, protection, prayer potions, combat potion,
 * cannon, then food in every slot left.
 */
public final class InventoryPlanner
{
	/** Without a kill-rate estimate, plan for this long a trip. */
	static final double DEFAULT_TRIP_MINUTES = 30;
	/** Never plan a trip longer than this; a full inventory rarely lasts longer. */
	static final double MAX_TRIP_MINUTES = 60;
	static final int MAX_PRAYER_POTIONS = 10;
	/** Food is what keeps you alive: other lines stop short of leaving fewer slots than this for it. */
	static final int MIN_FOOD_SLOTS = 4;
	/** Wiki: a prayer drains one point every (60 + 2 × prayer bonus) / drain effect ticks; 100 ticks a minute. */
	static final double TICKS_PER_MINUTE = 100;
	static final int PROTECTION_DRAIN = 12;

	private static final int RUNE_POUCH = ItemID.BH_RUNE_POUCH;

	private static final List<Integer> PRAYER_POTION = Arrays.asList(ItemID._4DOSEPRAYERRESTORE,
		ItemID._3DOSEPRAYERRESTORE, ItemID._2DOSEPRAYERRESTORE, ItemID._1DOSEPRAYERRESTORE);
	private static final List<Integer> SUPER_RESTORE = Arrays.asList(ItemID._4DOSE2RESTORE, ItemID._3DOSE2RESTORE,
		ItemID._2DOSE2RESTORE, ItemID._1DOSE2RESTORE);
	private static final List<Integer> SUPER_COMBAT = Arrays.asList(ItemID._4DOSE2COMBAT, ItemID._3DOSE2COMBAT,
		ItemID._2DOSE2COMBAT, ItemID._1DOSE2COMBAT);
	private static final List<Integer> RANGING = Arrays.asList(ItemID._4DOSERANGERSPOTION, ItemID._3DOSERANGERSPOTION,
		ItemID._2DOSERANGERSPOTION, ItemID._1DOSERANGERSPOTION);
	private static final List<Integer> MAGIC = Arrays.asList(ItemID._4DOSE1MAGIC, ItemID._3DOSE1MAGIC,
		ItemID._2DOSE1MAGIC, ItemID._1DOSE1MAGIC);
	private static final List<Integer> ANTIFIRE = Arrays.asList(ItemID._4DOSE1ANTIDRAGON, ItemID._3DOSE1ANTIDRAGON,
		ItemID._2DOSE1ANTIDRAGON, ItemID._1DOSE1ANTIDRAGON, ItemID._4DOSE2ANTIDRAGON, ItemID._3DOSE2ANTIDRAGON,
		ItemID._2DOSE2ANTIDRAGON, ItemID._1DOSE2ANTIDRAGON);

	/** Wiki prayer drain effects; higher drains faster. Unknown names count as 12, a typical top-tier prayer. */
	private static final Map<String, Integer> DRAIN = Map.ofEntries(
		Map.entry("Burst of Strength", 1), Map.entry("Clarity of Thought", 1), Map.entry("Sharp Eye", 1),
		Map.entry("Mystic Will", 1),
		Map.entry("Superhuman Strength", 6), Map.entry("Improved Reflexes", 6), Map.entry("Hawk Eye", 6),
		Map.entry("Mystic Lore", 6),
		Map.entry("Ultimate Strength", 12), Map.entry("Incredible Reflexes", 12), Map.entry("Eagle Eye", 12),
		Map.entry("Mystic Might", 12),
		Map.entry("Chivalry", 24), Map.entry("Piety", 24), Map.entry("Rigour", 24), Map.entry("Augury", 24));

	/** Everything the planner looks at. A builder because a dozen positional arguments are easy to mix up. */
	@Value
	@Builder
	public static class Request
	{
		@NonNull Location location;
		Monster monster;
		/** Best owned gear for the style; the planner leaves out what it already covers. */
		@NonNull Loadout loadout;
		@NonNull CombatStats stats;
		@NonNull Predicate<String> questDone;
		@NonNull OwnedItems owned;
		@NonNull List<Teleport> teleports;
		/** The task's required slayer items. */
		@Builder.Default List<ItemNeed> requiredItems = Collections.emptyList();
		/** Derived and task supplies, as the Prep tab lists them (antipoison, prayer, dragonfire, task extras). */
		@Builder.Default List<ItemNeed> supplies = Collections.emptyList();
		int killsLeft;
		/** 0 when unknown. */
		double killsPerHour;
		boolean useCannon;
		boolean wilderness;
	}

	private InventoryPlanner()
	{
	}

	public static InventoryPlan plan(Request r)
	{
		List<InventoryPlan.Line> out = new ArrayList<>();
		teleport(r, out);
		for (ItemNeed need : r.getRequiredItems())
		{
			if (!coveredByGear(need, r.getLoadout()))
			{
				out.add(itemLine(need.getName(), need.getItemIds(), 1, r.getOwned(), "Required for this task"));
			}
		}
		protection(r, out);
		prayer(r, out);
		combatPotion(r, out);
		cannon(r, out);
		food(r, out);
		return new InventoryPlan(Collections.unmodifiableList(out));
	}

	// ---- lines ----

	private static void teleport(Request r, List<InventoryPlan.Line> out)
	{
		Optional<Teleports.Choice> pick = Teleports.nearest(r.getTeleports(), r.getLocation(), r.getStats().getMagic(),
			r.getQuestDone(), r.getOwned());
		if (!pick.isPresent())
		{
			return;
		}
		Teleports.Choice c = pick.get();
		Teleport t = c.getTeleport();
		String where = "Lands ~" + c.getDistance() + " tiles from " + r.getLocation().getName();
		if (c.getItemId() >= 0)
		{
			out.add(new InventoryPlan.Line(t.isSpell() ? t.getName() + " tablet" : t.getName(), c.getItemId(), 1,
				true, where));
			return;
		}
		// Cast it: every rune type needs a slot unless a rune pouch holds them.
		boolean pouch = r.getOwned().count(RUNE_POUCH) > 0;
		boolean haveRunes = t.getRunes().keySet().stream().allMatch(id -> r.getOwned().count(id) > 0);
		int slots = pouch ? 1 : t.getRunes().size();
		out.add(new InventoryPlan.Line(t.getName() + " runes", pouch ? RUNE_POUCH : ItemID.LAWRUNE, slots, haveRunes,
			where + (pouch ? " (runes in your rune pouch)" : "")));
	}

	/** A slayer item the gear already wears (a slayer helmet covers the nose peg, earmuffs...) needs no slot. */
	private static boolean coveredByGear(ItemNeed need, Loadout l)
	{
		for (Equipment e : l.getBySlot().values())
		{
			if (need.getItemIds().contains(e.getItemId()))
			{
				return true;
			}
		}
		return false;
	}

	/** Antipoison/antivenom and dragonfire, from the Prep tab's supplies; prayer is counted separately. */
	private static void protection(Request r, List<InventoryPlan.Line> out)
	{
		for (ItemNeed need : r.getSupplies())
		{
			if (isPrayer(need))
			{
				continue;
			}
			if (Dragonfire.isNeed(need.getName()))
			{
				dragonfire(r, out);
				continue;
			}
			out.add(itemLine(need.getName(), need.getItemIds(), 1, r.getOwned(), "For this monster"));
		}
	}

	private static void dragonfire(Request r, List<InventoryPlan.Line> out)
	{
		Equipment shield = r.getLoadout().getBySlot().get("shield");
		if (shield != null && Dragonfire.SHIELDS.contains(shield.getItemId()))
		{
			return; // the gear already blocks it
		}
		if (Dragonfire.hasSuperAntifire(r.getOwned()))
		{
			out.add(itemLine("Super antifire", Dragonfire.SUPER_ANTIFIRES, 1, r.getOwned(),
				"Blocks dragonfire without a shield"));
		}
		else
		{
			out.add(itemLine("Antifire", ANTIFIRE, 1, r.getOwned(),
				"Your weapon leaves no room for a dragonfire shield"));
		}
	}

	private static boolean isPrayer(ItemNeed n)
	{
		return n.getName() != null && n.getName().toLowerCase(java.util.Locale.ROOT).startsWith("prayer");
	}

	/**
	 * Prayer potions when the Prep tab asks for them (no safespot and a monster that hits hard): enough doses for
	 * protection plus the offensive prayer the dps maths assumes, over the trip, after the points you start with.
	 */
	private static void prayer(Request r, List<InventoryPlan.Line> out)
	{
		if (r.getSupplies().stream().noneMatch(InventoryPlanner::isPrayer))
		{
			return;
		}
		int level = r.getStats().getPrayer();
		double minutes = tripMinutes(r);
		double perMinute = drainPerMinute(r);
		boolean restores = r.getOwned().count(PRAYER_POTION.get(0)) == 0 && anyOwned(SUPER_RESTORE, r.getOwned());
		String family = restores ? "Super restore" : "Prayer potion";
		int perDose = PrayerRunway.restorePerDose(family, level);
		double needed = Math.max(0, perMinute * minutes - level);
		int doses = (int) Math.ceil(needed / perDose);
		int potions = Math.min(Math.min(MAX_PRAYER_POTIONS, (doses + 3) / 4), roomBeforeFood(out));
		if (potions <= 0)
		{
			return;
		}
		List<Integer> ids = restores ? SUPER_RESTORE : PRAYER_POTION;
		long trip = Math.round(minutes);
		long covered = Math.round((level + potions * 4.0 * perDose) / perMinute);
		String reason = covered >= trip
			? String.format(java.util.Locale.ROOT, "Lasts the %d min trip at %.0f points/min", trip, perMinute)
			: String.format(java.util.Locale.ROOT, "Lasts ~%d of the %d min trip at %.0f points/min; pray only when needed",
				covered, trip, perMinute);
		out.add(itemLine(potions + " × " + family, ids, potions, r.getOwned(), reason));
	}

	/** Prayer points drained per minute: protection plus the assumed offensive prayer, slowed by the gear's prayer bonus. */
	static double drainPerMinute(Request r)
	{
		int effect = PROTECTION_DRAIN;
		for (String name : Boosts.prayer(r.getStats(), r.getLoadout().getStyle()).getNames())
		{
			effect += DRAIN.getOrDefault(name, 12);
		}
		int bonus = 0;
		for (Equipment e : r.getLoadout().getBySlot().values())
		{
			bonus += e.getBonuses().getOrDefault("prayer", 0);
		}
		double resistance = 60 + 2.0 * Math.max(0, bonus);
		return effect / resistance * TICKS_PER_MINUTE;
	}

	/** The time to finish the task at the estimated kill rate, capped at an hour; 30 minutes when unknown. */
	static double tripMinutes(Request r)
	{
		if (r.getKillsPerHour() <= 0 || r.getKillsLeft() <= 0)
		{
			return DEFAULT_TRIP_MINUTES;
		}
		return Math.min(MAX_TRIP_MINUTES, r.getKillsLeft() / r.getKillsPerHour() * 60);
	}

	private static void combatPotion(Request r, List<InventoryPlan.Line> out)
	{
		if (roomBeforeFood(out) <= 0)
		{
			return;
		}
		Style s = r.getLoadout().getStyle();
		List<Integer> ids = s == Style.RANGED ? RANGING : s == Style.MAGIC ? MAGIC : SUPER_COMBAT;
		String name = s == Style.RANGED ? "Ranging potion" : s == Style.MAGIC ? "Magic potion" : "Super combat potion";
		out.add(itemLine(name, ids, 1, r.getOwned(), "The damage estimate assumes it"));
	}

	private static void cannon(Request r, List<InventoryPlan.Line> out)
	{
		if (!r.isUseCannon() || !r.getLocation().isCannonAllowed() || roomBeforeFood(out) < 5)
		{
			return;
		}
		boolean set = anyOwned(CannonOwnership.SET_IDS, r.getOwned());
		boolean parts = anyOwned(CannonOwnership.BASE_IDS, r.getOwned());
		out.add(new InventoryPlan.Line("Dwarf multicannon", Collections.min(CannonOwnership.BASE_IDS), set && !parts ? 1 : 4, set || parts,
			"Cannon is on and allowed here"));
		out.add(itemLine("Cannonballs", Arrays.asList(ItemID.MCANNONBALL), 1, r.getOwned(), "For the cannon"));
	}

	/** Every slot left goes to food: what keeps you alive matters more than anything optional above it. */
	private static void food(Request r, List<InventoryPlan.Line> out)
	{
		int used = out.stream().mapToInt(InventoryPlan.Line::getSlots).sum();
		int slots = Math.max(0, InventoryPlan.SLOTS - used);
		if (slots == 0)
		{
			return;
		}
		Optional<FoodItems.Food> pick = FoodItems.pick(r.getOwned()::count, r.isWilderness());
		if (pick.isPresent())
		{
			FoodItems.Food f = pick.get();
			int have = r.getOwned().count(f.getItemId());
			out.add(new InventoryPlan.Line(slots + " × " + f.getDisplayName(), f.getItemId(), slots, have >= slots,
				have >= slots ? "Fills the rest" : "Fills the rest; you have " + have));
		}
		else
		{
			out.add(new InventoryPlan.Line(slots + " × Food", FoodItems.Food.SHARK.getItemId(), slots, false,
				"No food in your bank"));
		}
	}

	// ---- helpers ----

	private static int roomBeforeFood(List<InventoryPlan.Line> out)
	{
		int used = out.stream().mapToInt(InventoryPlan.Line::getSlots).sum();
		return Math.max(0, InventoryPlan.SLOTS - MIN_FOOD_SLOTS - used);
	}

	/** A line for the first owned variant (pictured), else the first listed. */
	private static InventoryPlan.Line itemLine(String label, List<Integer> ids, int slots, OwnedItems owned, String reason)
	{
		int pictured = ids.isEmpty() ? 0 : ids.get(0);
		boolean have = false;
		for (int id : ids)
		{
			if (owned.count(id) > 0)
			{
				pictured = id;
				have = true;
				break;
			}
		}
		return new InventoryPlan.Line(label, pictured, slots, have, reason);
	}

	private static boolean anyOwned(Collection<Integer> ids, OwnedItems owned)
	{
		return ids.stream().anyMatch(id -> owned.count(id) > 0);
	}
}
