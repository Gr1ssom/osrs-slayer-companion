package com.slayercompanion.session;

import com.slayercompanion.session.CannonOwnership.Source;
import com.slayercompanion.session.CannonSetting.Choice;
import org.junit.Test;
import static org.junit.Assert.*;

public class CannonSettingTest
{
	@Test
	public void autoFollowsOwnership()
	{
		assertTrue(CannonSetting.resolve(Choice.AUTO, Source.BANK));
		assertTrue(CannonSetting.resolve(Choice.AUTO, Source.PLACED));
		assertFalse(CannonSetting.resolve(Choice.AUTO, Source.NONE));
	}

	@Test
	public void onAndOffOverrideOwnership()
	{
		assertTrue(CannonSetting.resolve(Choice.ON, Source.NONE));
		assertFalse(CannonSetting.resolve(Choice.OFF, Source.BANK));
	}

	@Test
	public void hints()
	{
		assertEquals("On because a cannon is in your bank", CannonSetting.hint(Choice.AUTO, Source.BANK));
		assertEquals("Off: no cannon found", CannonSetting.hint(Choice.AUTO, Source.NONE));
		assertEquals("You turned this on", CannonSetting.hint(Choice.ON, Source.NONE));
		assertEquals("You turned this off", CannonSetting.hint(Choice.OFF, Source.BANK));
		for (Source s : Source.values())
		{
			assertNotNull(CannonSetting.hint(Choice.AUTO, s));
		}
	}

	@Test
	public void defaultsToAutoAndOff()
	{
		CannonSetting c = new CannonSetting();
		assertEquals(Choice.AUTO, c.choice());
		assertFalse(c.useCannon());
		assertEquals(Choice.AUTO, Choice.parse(null));
		assertEquals(Choice.AUTO, Choice.parse("junk"));
		assertEquals(Choice.OFF, Choice.parse("OFF"));
	}

	@Test
	public void settersReportChanges()
	{
		CannonSetting c = new CannonSetting();
		assertFalse(c.setChoice(Choice.AUTO));
		assertTrue(c.setChoice(Choice.ON));
		assertTrue(c.useCannon());
		assertTrue(c.setSource(Source.BANK));
		assertFalse(c.setSource(Source.BANK));
	}

	@Test
	public void noneIsIgnoredUntilBankSeenThisSession()
	{
		CannonSetting c = new CannonSetting();
		c.setSource(Source.BANK); // remembered from last session
		assertFalse(c.observe(Source.NONE, false));
		assertTrue(c.useCannon());
		assertTrue(c.observe(Source.NONE, true));
		assertFalse(c.useCannon());
	}

	@Test
	public void ownedFindingCountsWithoutBank()
	{
		CannonSetting c = new CannonSetting();
		assertTrue(c.observe(Source.CARRIED, false));
		assertEquals(Source.CARRIED, c.source());
	}
}
