package cc.fox.bcsfurnishings.fashion;

/**
 * Player-facing fashion shipping switch. Items, mixins, hide-armor packets,
 * and skin overlay stay registered either way. Phase 1 gacha still cannot roll
 * fashion because {@code GachaLoot.WEIGHT_FASHION} is 0.
 */
public final class FashionShipping {
	public static final boolean VISIBLE = true;

	private FashionShipping() {
	}
}
