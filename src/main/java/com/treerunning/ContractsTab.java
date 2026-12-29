package com.treerunning;

import com.treerunning.core.ContractBook;
import com.treerunning.data.ContractCrop;
import java.awt.Color;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import javax.swing.Box;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;

/**
 * The Contracts tab: your Farming Guild contract, what to pay to protect it, when it'll be ready,
 * and what the finished ones earned.
 */
final class ContractsTab
{
	/** How many finished contracts are listed. The total covers them all. */
	private static final int LISTED = 8;

	private ContractsTab()
	{
	}

	static void build(JPanel into, PanelData d)
	{
		into.removeAll();
		if (!d.loggedIn)
		{
			into.add(TreeRunningPanel.text("Log in and your contract will show up here.", TreeRunningPanel.MUTED));
			return;
		}
		ContractBook.Status s = d.contractStatus;
		long now = System.currentTimeMillis();

		JPanel current = card(into, "Current contract");
		if (s.crop == null)
		{
			current.add(TreeRunningPanel.heading("No contract"));
			current.add(TreeRunningPanel.text("Ask Guildmaster Jane for one at the Farming Guild.", TreeRunningPanel.MUTED));
		}
		else
		{
			current.add(TreeRunningPanel.heading(s.crop.getName()));
			current.add(TreeRunningPanel.text("Plant: " + s.crop.getSeedName(), TreeRunningPanel.MUTED));
			addStatus(current, s, now);
		}

		if (s.packWaiting)
		{
			card(into, "Seed pack").add(TreeRunningPanel.text("Open your seed pack and press Take-all.", TreeRunningPanel.GOOD));
		}

		if (s.crop != null && s.phase != ContractBook.Phase.HAND_IN)
		{
			if (s.phase != ContractBook.Phase.READY && s.phase != ContractBook.Phase.CHECK_HEALTH)
			{
				addPayment(card(into, "Protection payment"), d, s, now);
			}
		}
		if (s.crop != null)
		{
			addSteps(card(into, "Steps"), s);
		}

		List<ContractBook.Contract> history = d.contracts.history;
		if (history.isEmpty())
		{
			return;
		}
		addProfit(into, history.get(history.size() - 1));

		JPanel past = card(into, "Past contracts");
		for (int i = history.size() - 1; i >= 0 && i >= history.size() - LISTED; i--)
		{
			ContractBook.Contract c = history.get(i);
			past.add(TreeRunningPanel.gpRow(c.crop().getName(), c.profit()));
		}
		past.add(Box.createVerticalStrut(3));
		past.add(TreeRunningPanel.gpRow("All contracts", d.contracts.total()));
	}

	private static void addStatus(JPanel card, ContractBook.Status s, long now)
	{
		String line;
		Color colour = TreeRunningPanel.WARN;
		switch (s.phase)
		{
			case NOT_SEEN:
				line = "Walk past the patch so I can check on it.";
				colour = TreeRunningPanel.MUTED;
				break;
			case NOT_PLANTED:
				line = "Not planted yet";
				break;
			case BUSY:
				line = "The patch has " + s.busyCrop + " in it.";
				break;
			case GROWING:
				line = "Ready in " + until(s.readyAt - now) + " (about "
					+ Instant.ofEpochMilli(s.readyAt).atZone(ZoneId.systemDefault()).format(TreeRunningPanel.CLOCK) + ")";
				break;
			case DISEASED:
				line = "Diseased! Go and cure it.";
				colour = TreeRunningPanel.BAD;
				break;
			case DEAD:
				line = "It died. Clear it and plant again.";
				colour = TreeRunningPanel.BAD;
				break;
			case CHECK_HEALTH:
				line = "Ready! Check its health.";
				colour = TreeRunningPanel.GOOD;
				break;
			case READY:
				line = "Ready! Harvest it.";
				colour = TreeRunningPanel.GOOD;
				break;
			case HAND_IN:
				line = "Done. Talk to Jane for your seed pack.";
				colour = TreeRunningPanel.GOOD;
				break;
			default:
				return;
		}
		card.add(TreeRunningPanel.text(line, colour));
	}

	/** Hours and minutes, without seconds that would only tick when something else changes. */
	private static String until(long ms)
	{
		long minutes = Math.max(1, (ms + 59_999) / 60_000);
		return minutes < 60 ? minutes + "m" : minutes / 60 + "h " + minutes % 60 + "m";
	}

	private static void addPayment(JPanel card, PanelData d, ContractBook.Status s, long now)
	{
		ContractCrop crop = s.crop;
		if (s.lily == ContractBook.Lily.PROTECTING)
		{
			card.add(TreeRunningPanel.text("Your white lily protects it. No payment needed.", TreeRunningPanel.GOOD));
			return;
		}
		if (crop.getPaymentQuantity() == 0)
		{
			card.add(TreeRunningPanel.text("None. This crop can't be protected.", ColorScheme.LIGHT_GRAY_COLOR));
			return;
		}
		card.add(TreeRunningPanel.heading(crop.getPaymentQuantity() + " x " + crop.getPaymentName()));
		if (s.paid)
		{
			card.add(TreeRunningPanel.text("Paid", TreeRunningPanel.GOOD));
		}
		else
		{
			int have = d.contractPaymentHave;
			boolean enough = have >= crop.getPaymentQuantity();
			card.add(TreeRunningPanel.text("You have " + have + (enough ? "" : ", " + (crop.getPaymentQuantity() - have) + " short"),
				enough ? TreeRunningPanel.GOOD : TreeRunningPanel.BAD));
			if (d.bankSeenAt == 0)
			{
				card.add(TreeRunningPanel.text("Open your bank so I can count what's in it.", TreeRunningPanel.MUTED));
			}
		}
		if (s.lily == ContractBook.Lily.GROWING)
		{
			card.add(TreeRunningPanel.text("Your white lily will protect it once grown, in " + until(s.lilyReadyAt - now) + ".",
				TreeRunningPanel.MUTED));
		}
	}

	private static void addSteps(JPanel card, ContractBook.Status s)
	{
		int at;
		switch (s.phase)
		{
			case GROWING:
			case DISEASED:
				at = 1;
				break;
			case CHECK_HEALTH:
			case READY:
				at = 2;
				break;
			case HAND_IN:
				at = 3;
				break;
			default:
				at = 0;
				break;
		}
		boolean pay = s.crop.getPaymentQuantity() > 0 && s.lily != ContractBook.Lily.PROTECTING;
		// Planted without paying: don't tick off a payment that wasn't made.
		String[] steps = {pay && (at == 0 || s.paid) ? "Plant and pay" : "Plant", "Wait for it to grow",
			s.crop.needsHealthCheck() ? "Check its health" : "Harvest it", "Hand in to Jane", "Take all from the seed pack"};
		for (int i = 0; i < steps.length; i++)
		{
			card.add(TreeRunningPanel.text((i < at ? "✓ " : "• ") + steps[i],
				i < at ? TreeRunningPanel.GOOD : i == at ? TreeRunningPanel.WARN : ColorScheme.LIGHT_GRAY_COLOR));
		}
	}

	private static void addProfit(JPanel into, ContractBook.Contract c)
	{
		JPanel card = card(into, "Profit: last contract");
		card.add(TreeRunningPanel.text(c.crop().getName(), TreeRunningPanel.MUTED));
		card.add(TreeRunningPanel.gpRow("Harvest", c.harvestValue));
		for (ContractBook.Loot l : c.loot)
		{
			card.add(TreeRunningPanel.gpRow(l.name + (l.quantity > 1 ? " x" + l.quantity : ""), l.value));
		}
		if (c.seedCost > 0)
		{
			card.add(TreeRunningPanel.gpRow(c.crop().getSeedName(), -c.seedCost));
		}
		if (c.paymentCost > 0)
		{
			card.add(TreeRunningPanel.gpRow("Protection", -c.paymentCost));
		}
		if (c.compostCost > 0)
		{
			card.add(TreeRunningPanel.gpRow("Compost", -c.compostCost));
		}
		card.add(Box.createVerticalStrut(3));
		card.add(TreeRunningPanel.gpRow("Total", c.profit()));
	}

	/** A titled box, added to the tab. */
	private static JPanel card(JPanel into, String title)
	{
		JPanel card = TreeRunningPanel.column();
		card.setOpaque(true);
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(new EmptyBorder(0, 6, 6, 6));
		card.setAlignmentX(JPanel.LEFT_ALIGNMENT);
		card.add(TreeRunningPanel.section(title));
		into.add(card);
		into.add(Box.createVerticalStrut(6));
		return card;
	}
}
