package com.slayercompanion.ui;

import lombok.Value;

/**
 * What the on-task ring overlay shows: kills left in a progress ring, the task name, one short line of pace,
 * and the most urgent supply warning (if any). Built from the On task tab's model so both always agree.
 */
@Value
public class TaskOverlayModel
{
	/** Kills left, drawn inside the ring. */
	int remaining;
	/** Fraction of the task done, 0-1, for the ring. */
	double progress;
	String taskName;
	/** "~21 min · 113/hr" once timing is known, else "80 of 120 done". */
	String pace;
	/** First supply that runs out before the task ends (food, prayer, finishing item, cannonballs), or null. */
	String warning;

	/** Null when there is no task: the overlay draws nothing. */
	public static TaskOverlayModel from(OnTaskModel m)
	{
		if (m == null || m.isNoTask() || m.getTaskName() == null)
		{
			return null;
		}
		String time = statValue(m, "Time left");
		String kph = statValue(m, "Kills / hr");
		String pace;
		if (!m.isTimingHidden() && time != null && kph != null)
		{
			pace = time + " · " + kph + "/hr";
		}
		else
		{
			pace = (m.getTotal() - m.getRemaining()) + " of " + m.getTotal() + " done";
		}
		String warning = null;
		for (OnTaskModel.Supply s : m.getSupplies())
		{
			if (s.getWarning() != null)
			{
				warning = s.getWarning();
				break;
			}
		}
		return new TaskOverlayModel(m.getRemaining(), m.getProgress(), m.getTaskName(), pace, warning);
	}

	/** "~21 min", "113"; null when the stat is missing or not known yet. */
	private static String statValue(OnTaskModel m, String label)
	{
		for (OnTaskModel.Stat s : m.getStats())
		{
			if (s.getLabel().equals(label))
			{
				String v = s.getValue() + s.getUnit();
				return v.startsWith("—") ? null : v;
			}
		}
		return null;
	}
}
