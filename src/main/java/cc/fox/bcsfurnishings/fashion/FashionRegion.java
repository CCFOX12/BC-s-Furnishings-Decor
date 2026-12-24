package cc.fox.bcsfurnishings.fashion;

/**
 * 64×64 player-skin UV masks. {@link #LEGS} and {@link #FEET} partition every
 * inner/outer leg pixel with no overlap so a bottom + shoes pair can restore
 * the source PNG losslessly. {@link #LONG_TOP} is chest plus the same upper-leg
 * partition as {@link #LEGS}; overlay order FEET→LEGS→CHEST puts its hem on
 * top of mixed pants, and punch-out skips {@link #FEET} pixels.
 */
public enum FashionRegion {
	HEAD,
	CHEST,
	LONG_TOP,
	LEGS,
	FEET,
	FULL_BODY,
	ALL;

	public static final int DEFAULT_BOOT_ROWS = 4;
	private static final int SKIN = 64;
	private static final int[][] HEAD_PAIRS = {
			{0, 0, 32, 0, 32, 16}
	};
	private static final int[][] CHEST_PAIRS = {
			{16, 16, 16, 32, 24, 16},
			{40, 16, 40, 32, 16, 16},
			{32, 48, 48, 48, 16, 16}
	};
	private static final int[][] LEG_PAIRS = {
			{0, 16, 0, 32, 16, 16},
			{16, 48, 0, 48, 16, 16}
	};
	private static final int[][] FULL_BODY_PAIRS = {
			{16, 16, 16, 32, 24, 16},
			{40, 16, 40, 32, 16, 16},
			{32, 48, 48, 48, 16, 16},
			{0, 16, 0, 32, 16, 16},
			{16, 48, 0, 48, 16, 16}
	};
	private static final int[][] ALL_PAIRS = {
			{0, 0, 32, 0, 32, 16},
			{0, 16, 0, 32, 16, 16},
			{16, 16, 16, 32, 24, 16},
			{40, 16, 40, 32, 16, 16},
			{16, 48, 0, 48, 16, 16},
			{32, 48, 48, 48, 16, 16}
	};

	public boolean containsPixel(int x, int y) {
		return containsPixel(x, y, DEFAULT_BOOT_ROWS);
	}

	public boolean containsPixel(int x, int y, int bootRows) {
		if (x < 0 || x >= SKIN || y < 0 || y >= SKIN) {
			return false;
		}
		int rows = Math.clamp(bootRows, 1, 11);
		return switch (this) {
			case HEAD -> inHead(x, y);
			case CHEST -> inChest(x, y);
			case LONG_TOP -> inChest(x, y) || inLegPartition(x, y, false, rows);
			case LEGS -> inLegPartition(x, y, false, rows);
			case FEET -> inLegPartition(x, y, true, rows);
			case FULL_BODY -> inChest(x, y) || inLegPartition(x, y, false, rows) || inLegPartition(x, y, true, rows);
			case ALL -> true;
		};
	}

	public int[][] layerPairs() {
		return switch (this) {
			case HEAD -> HEAD_PAIRS;
			case CHEST -> CHEST_PAIRS;
			case LEGS, FEET -> LEG_PAIRS;
			case LONG_TOP, FULL_BODY -> FULL_BODY_PAIRS;
			case ALL -> ALL_PAIRS;
		};
	}

	private static boolean inHead(int x, int y) {
		return y < 16;
	}

	private static boolean inChest(int x, int y) {
		return inRect(x, y, 16, 16, 24, 16)
				|| inRect(x, y, 16, 32, 24, 16)
				|| inRect(x, y, 40, 16, 16, 16)
				|| inRect(x, y, 40, 32, 16, 16)
				|| inRect(x, y, 32, 48, 16, 16)
				|| inRect(x, y, 48, 48, 16, 16);
	}

	private static boolean inLegPartition(int x, int y, boolean feet, int bootRows) {
		return inLimbPartition(x, y, 0, 16, feet, bootRows)
				|| inLimbPartition(x, y, 0, 32, feet, bootRows)
				|| inLimbPartition(x, y, 16, 48, feet, bootRows)
				|| inLimbPartition(x, y, 0, 48, feet, bootRows);
	}

	private static boolean inLimbPartition(int x, int y, int originX, int originY, boolean feet, int bootRows) {
		if (!inRect(x, y, originX, originY, 16, 16)) {
			return false;
		}
		int localX = x - originX;
		int localY = y - originY;
		if (localY < 4) {
			boolean bottomLid = localX >= 8 && localX < 12;
			return feet ? bottomLid : !bottomLid;
		}
		int sideRow = localY - 4;
		boolean boot = sideRow >= 12 - bootRows;
		return feet ? boot : !boot;
	}

	private static boolean inRect(int x, int y, int originX, int originY, int width, int height) {
		return x >= originX && x < originX + width && y >= originY && y < originY + height;
	}
}
