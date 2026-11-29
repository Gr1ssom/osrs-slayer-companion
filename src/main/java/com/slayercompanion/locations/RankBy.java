package com.slayercompanion.locations;

/** How the Where to go list picks its Best pick and orders the rest. */
public enum RankBy
{
	FASTEST_XP("Fastest XP"),
	MOST_PROFIT("Most profit"),
	CLOSEST("Closest");

	private final String displayName;

	RankBy(String displayName)
	{
		this.displayName = displayName;
	}

	public String displayName()
	{
		return displayName;
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
