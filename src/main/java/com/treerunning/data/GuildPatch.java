package com.treerunning.data;

/**
 * The Farming Guild patches a contract can be grown in, with each one's varbit and gardener
 * (from RuneLite's Time Tracking). A gardener with several patches asks which one by number.
 */
public enum GuildPatch
{
	ALLOTMENT_NORTH(PatchKind.ALLOTMENT, 4773, 8535, 1, "allotment"),
	ALLOTMENT_SOUTH(PatchKind.ALLOTMENT, 4774, 8535, 2, "allotment"),
	FLOWER(PatchKind.FLOWER, 7906, -1, -1, "flower patch"),
	BUSH(PatchKind.BUSH, 4772, 8535, 3, "bush patch"),
	HERB(PatchKind.HERB, 4775, -1, -1, "herb patch"),
	TREE(PatchKind.TREE, 7905, 8534, -1, "tree patch"),
	FRUIT_TREE(PatchKind.FRUIT_TREE, 7909, 8533, -1, "fruit tree patch"),
	CACTUS(PatchKind.CACTUS, 7904, 8535, 0, "cactus patch"),
	CELASTRUS(PatchKind.CELASTRUS, 7910, 8629, -1, "celastrus patch"),
	REDWOOD(PatchKind.REDWOOD, 7907, 8536, -1, "redwood patch");

	private final PatchKind kind;
	private final int varbit;
	private final int gardener;
	private final int option;
	private final String displayName;

	GuildPatch(PatchKind kind, int varbit, int gardener, int option, String displayName)
	{
		this.kind = kind;
		this.varbit = varbit;
		this.gardener = gardener;
		this.option = option;
		this.displayName = displayName;
	}

	public PatchKind getKind()
	{
		return kind;
	}

	public int getVarbit()
	{
		return varbit;
	}

	/** The gardener's NPC ID, or -1. */
	public int getGardener()
	{
		return gardener;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	/** The patch you paid: this gardener, and the option you picked if they have several. */
	public static GuildPatch paidTo(int npcId, int option)
	{
		for (GuildPatch p : values())
		{
			if (p.gardener == npcId && (p.option < 0 || p.option == option))
			{
				return p;
			}
		}
		return null;
	}

	/** The kind of patch named in "You treat the ... with compost", or null. */
	public static PatchKind kindComposted(String what)
	{
		String s = what.toLowerCase();
		for (String[] word : new String[][]{{"allotment", "ALLOTMENT"}, {"flower", "FLOWER"}, {"bush", "BUSH"},
			{"herb", "HERB"}, {"fruit", "FRUIT_TREE"}, {"cactus", "CACTUS"}, {"celastrus", "CELASTRUS"},
			{"redwood", "REDWOOD"}, {"tree", "TREE"}})
		{
			if (s.contains(word[0]))
			{
				return PatchKind.valueOf(word[1]);
			}
		}
		return null;
	}
}
