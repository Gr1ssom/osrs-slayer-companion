package com.slayercompanion.locations;

import com.slayercompanion.data.Location;
import lombok.Data;

@Data
public class RankedLocation
{
	private Location location;
	private boolean usable;
	/** Why the location is unusable; null when usable. */
	private String lockedReason;
	private boolean hasSafespot;
	private double travelSeconds;
	/** travelSeconds is Shortest Path's route time rather than a straight-line estimate. */
	private boolean travelRouted;
	/** XP/hr as ranked: with the cannon when {@link #usesCannon}. */
	private double xpPerHour;
	/** Loot GP/hr as ranked (before cannonballs): with the cannon when {@link #usesCannon}. */
	private double gpPerHour;
	/** "Use my cannon" is on and this spot allows a cannon, so the rates above include it. */
	private boolean usesCannon;
	/** Steel cannonballs fired per hour times their price; 0 without a cannon. */
	private double cannonCostPerHour;
	/** gpPerHour minus cannonCostPerHour. */
	private double profitPerHour;
	/** The same spot without a cannon (equal to the ranked figures when usesCannon is false). */
	private double noCannonXpPerHour;
	private double noCannonProfitPerHour;
	/** Cannoning here, and the extra loot covers the balls: profitPerHour >= noCannonProfitPerHour. */
	private boolean cannonPaysForItself;
	private boolean recommended;
	private String why;
	/** One or two plain sentences comparing this spot with the Best pick (or the Best pick with the runner-up). */
	private String tradeoff;
}
