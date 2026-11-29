package com.slayercompanion.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class TaskOverlayModelTest
{
	private static OnTaskModel model(boolean timingHidden, List<OnTaskModel.Stat> stats, List<OnTaskModel.Supply> supplies)
	{
		return new OnTaskModel(false, null, "Hellhounds", 40, 120, 80 / 120.0, stats, timingHidden, null, null,
			null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
			"Hellhounds", null, null, supplies, -1, -1, false);
	}

	private static final List<OnTaskModel.Stat> TIMED = Arrays.asList(
		new OnTaskModel.Stat("Time left", "~21", " min"),
		new OnTaskModel.Stat("Kills / hr", "113", ""));

	@Test
	public void noTaskDrawsNothing()
	{
		assertNull(TaskOverlayModel.from(OnTaskModel.noTask()));
		assertNull(TaskOverlayModel.from(null));
	}

	@Test
	public void paceShowsTimeAndKillsPerHourOnceKnown()
	{
		TaskOverlayModel m = TaskOverlayModel.from(model(false, TIMED, Collections.emptyList()));
		assertEquals("~21 min · 113/hr", m.getPace());
		assertEquals(40, m.getRemaining());
		assertEquals("Hellhounds", m.getTaskName());
		assertNull(m.getWarning());
	}

	@Test
	public void paceFallsBackToProgressBeforeTiming()
	{
		List<OnTaskModel.Stat> unknown = Arrays.asList(
			new OnTaskModel.Stat("Time left", "—", ""), new OnTaskModel.Stat("Kills / hr", "—", ""));
		assertEquals("80 of 120 done", TaskOverlayModel.from(model(true, unknown, Collections.emptyList())).getPace());
	}

	@Test
	public void warningIsTheFirstSupplyThatRunsShort()
	{
		List<OnTaskModel.Supply> supplies = Arrays.asList(
			new OnTaskModel.Supply("Food", 1, null, "30 left", null, 120, 1, 0.3, false),
			new OnTaskModel.Supply("Prayer", -1, "prayer", "Lasts ~15 kills", "Prayer runs out ~25 kills before task end",
				15, 0.4, -1, true),
			new OnTaskModel.Supply("Cannonballs", 2, null, "~86 kills", "Cannonballs run out", 10, 0.2, -1, true));
		assertEquals("Prayer runs out ~25 kills before task end",
			TaskOverlayModel.from(model(false, TIMED, supplies)).getWarning());
	}
}
