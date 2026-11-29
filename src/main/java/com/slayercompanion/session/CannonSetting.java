package com.slayercompanion.session;

import com.slayercompanion.session.CannonOwnership.Source;

/**
 * The "Use my cannon" switch: AUTO follows whether a cannon is owned, ON and OFF are the player's override.
 * Holds the last known ownership so the answer is right before the bank is opened this session. Plain Java;
 * the plugin persists {@link #choice()} and {@link #source()} and refreshes the panel when a setter returns true.
 */
public class CannonSetting
{
	public enum Choice
	{
		AUTO, ON, OFF;

		/** Parses a saved name; {@link #AUTO} for null or unknown. */
		public static Choice parse(String saved)
		{
			if (saved != null)
			{
				for (Choice c : values())
				{
					if (c.name().equals(saved))
					{
						return c;
					}
				}
			}
			return AUTO;
		}
	}

	// Volatile: written on the client thread, may be read by the panel on the Swing thread.
	private volatile Choice choice = Choice.AUTO;
	private volatile Source source = Source.NONE;

	public Choice choice()
	{
		return choice;
	}

	public Source source()
	{
		return source;
	}

	/** @return whether the choice changed */
	public boolean setChoice(Choice c)
	{
		if (c == null || c == choice)
		{
			return false;
		}
		choice = c;
		return true;
	}

	/** @return whether the ownership changed */
	public boolean setSource(Source s)
	{
		if (s == null || s == source)
		{
			return false;
		}
		source = s;
		return true;
	}

	/**
	 * Takes a fresh ownership reading. Without a bank reading this session, "none found" is not trusted (the
	 * cannon may be in the bank), so the last known answer is kept.
	 *
	 * @return whether the ownership changed
	 */
	public boolean observe(Source found, boolean bankKnown)
	{
		if (!found.owned() && !bankKnown)
		{
			return false;
		}
		return setSource(found);
	}

	public boolean useCannon()
	{
		return resolve(choice, source);
	}

	public String hint()
	{
		return hint(choice, source);
	}

	public static boolean resolve(Choice choice, Source source)
	{
		switch (choice)
		{
			case ON:
				return true;
			case OFF:
				return false;
			default:
				return source.owned();
		}
	}

	/** One short line under the switch saying why it is on or off. */
	public static String hint(Choice choice, Source source)
	{
		switch (choice)
		{
			case ON:
				return "You turned this on";
			case OFF:
				return "You turned this off";
			default:
				break;
		}
		switch (source)
		{
			case PLACED:
				return "On because your cannon is set up";
			case BANK:
				return "On because a cannon is in your bank";
			case CARRIED:
				return "On because you're carrying a cannon";
			case BANK_AND_CARRIED:
				return "On because you own a cannon";
			default:
				return "Off: no cannon found";
		}
	}
}
