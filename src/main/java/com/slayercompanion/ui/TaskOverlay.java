package com.slayercompanion.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.BooleanSupplier;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.ComponentConstants;

/**
 * Small on-task badge for players who keep the sidebar closed: a progress ring with kills left, the task
 * name and pace beside it, and a warning chip underneath only when a supply won't last the task.
 * Movable like any RuneLite overlay; top-left by default.
 */
public class TaskOverlay extends Overlay
{
	static final int RING = 40;
	private static final float STROKE = 5f;
	private static final int PAD = 4;
	private static final int GAP = 7;
	private static final int CHIP_GAP = 4;
	private static final Color TRACK = new Color(0, 0, 0, 140);
	private static final Color HOLE = new Color(40, 33, 24, 235);
	private static final Color CHIP_BG = new Color(90, 31, 18, 210);
	private static final Color CHIP_EDGE = new Color(0, 0, 0, 150);
	private static final Color SHADOW = Color.BLACK;

	private final BooleanSupplier showWarnings;
	private volatile TaskOverlayModel model;

	public TaskOverlay(BooleanSupplier showWarnings)
	{
		this.showWarnings = showWarnings;
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(OverlayPriority.LOW);
	}

	public void setModel(TaskOverlayModel model)
	{
		this.model = model;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		TaskOverlayModel m = model;
		if (m == null)
		{
			return null;
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		Font title = FontManager.getRunescapeBoldFont();
		Font small = FontManager.getRunescapeSmallFont();
		FontMetrics tm = g.getFontMetrics(title);
		FontMetrics sm = g.getFontMetrics(small);

		int textW = Math.max(tm.stringWidth(m.getTaskName()), sm.stringWidth(m.getPace()));
		int h = RING + PAD * 2;
		int w = PAD + RING + GAP + textW + h / 2;

		// Pill background in RuneLite's standard overlay colour, so it sits with other overlays.
		g.setColor(ComponentConstants.STANDARD_BACKGROUND_COLOR);
		g.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));

		// Ring: dark track, green arc clockwise from the top, dark hole, kills left in the middle.
		int r0 = PAD;
		g.setColor(TRACK);
		g.fill(new Ellipse2D.Double(r0, r0, RING, RING));
		g.setColor(Ui.OK);
		g.setStroke(new BasicStroke(STROKE, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
		double inset = STROKE / 2;
		double extent = -360 * Math.max(0, Math.min(1, m.getProgress()));
		g.draw(new Arc2D.Double(r0 + inset, r0 + inset, RING - STROKE, RING - STROKE, 90, extent, Arc2D.OPEN));
		g.setColor(HOLE);
		g.fill(new Ellipse2D.Double(r0 + STROKE, r0 + STROKE, RING - STROKE * 2, RING - STROKE * 2));

		String n = String.valueOf(m.getRemaining());
		g.setFont(title);
		int nx = r0 + (RING - tm.stringWidth(n)) / 2;
		int ny = r0 + (RING + tm.getAscent() - tm.getDescent()) / 2;
		text(g, n, nx, ny, Ui.TEXT);

		// Task name and pace.
		int tx = r0 + RING + GAP;
		int lineGap = 2;
		int block = tm.getAscent() + lineGap + sm.getAscent();
		int ty = (h - block) / 2 + tm.getAscent();
		text(g, m.getTaskName(), tx, ty, Ui.ORANGE);
		g.setFont(small);
		text(g, m.getPace(), tx, ty + lineGap + sm.getAscent(), Ui.MUTED);

		int totalH = h;
		int totalW = w;
		if (m.getWarning() != null && showWarnings.getAsBoolean())
		{
			String warn = m.getWarning();
			int cw = sm.stringWidth(warn) + 16;
			int ch = sm.getAscent() + 8;
			int cy = h + CHIP_GAP;
			g.setColor(CHIP_BG);
			RoundRectangle2D chip = new RoundRectangle2D.Double(0, cy, cw, ch, ch, ch);
			g.fill(chip);
			g.setColor(CHIP_EDGE);
			g.setStroke(new BasicStroke(1f));
			g.draw(chip);
			text(g, warn, 8, cy + 4 + sm.getAscent() - 1, Ui.WARN_TEXT);
			totalH = cy + ch + 1;
			totalW = Math.max(w, cw + 1);
		}
		return new Dimension(totalW, totalH);
	}

	private static void text(Graphics2D g, String s, int x, int y, Color c)
	{
		g.setColor(SHADOW);
		g.drawString(s, x + 1, y + 1);
		g.setColor(c);
		g.drawString(s, x, y);
	}
}
