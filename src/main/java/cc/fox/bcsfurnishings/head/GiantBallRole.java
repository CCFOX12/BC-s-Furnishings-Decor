package cc.fox.bcsfurnishings.head;

import net.minecraft.util.StringRepresentable;

public enum GiantBallRole implements StringRepresentable {
	SINGLE("single"),
	MASTER("master"),
	PART("part");

	private final String name;

	GiantBallRole(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}
}
